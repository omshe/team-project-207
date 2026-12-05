"""One opt-in CUDA run with balanced cyclic sampling and verified recovery.

Importing this module never trains. smoke_check() is a tiny CPU engineering
check on throwaway weights; train() refuses to run without explicit permission,
CUDA and confirmed persistent storage. No source-test data is used by training.
"""
from __future__ import annotations

import copy
import hashlib
import json
import math
import os
from pathlib import Path
import platform
import random
import shutil
import sys
import tempfile
import time
import uuid

import numpy as np
import torch
from torch import nn
from torch.nn import functional as F

from .model import ARCHITECTURE, LABELS, SpellCNN

CHECKPOINT_SCHEMA = "spellcnn-checkpoint/1"
AUGMENTATION_VERSION = "actual-ink-fit-v2"


def sha256_file(path):
    digest = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for part in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(part)
    return digest.hexdigest()


def canonical_hash(value):
    return hashlib.sha256(json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False).encode()).hexdigest()


def _resolve(directory, filename):
    root = Path(directory).resolve()
    path = (root / filename).resolve()
    if not path.is_relative_to(root):
        raise ValueError("Prepared artifact path escapes its package.")
    return path


def _file_hash(entry, kind):
    # Support explicit *_sha256 fields, or a hashes dictionary.
    return entry.get(kind + "_sha256") or entry.get("hashes", {}).get(kind) or entry.get(kind + "_file_sha256")


def verify_prepared(prepared_dir, include_tests=False):
    """Verify bytes/mapping/shapes. Training does not open source-test arrays."""
    directory = Path(prepared_dir)
    manifest = json.loads((directory / "manifest.json").read_text())
    if manifest.get("schema_version") != "spellcnn-prepared/1" or manifest.get("mapping_revision") != "eight-spells-v2" or manifest.get("labels") != LABELS:
        raise ValueError("Stale or incompatible dataset mapping.")
    if not isinstance(manifest.get("dataset_hash"), str) or len(manifest["dataset_hash"]) != 64:
        raise ValueError("Missing frozen dataset hash.")
    if manifest.get("dataset_hash_recipe"):
        identity = {k:v for k,v in manifest.items() if k not in ("dataset_hash", "dataset_hash_recipe")}
        if canonical_hash(identity) != manifest["dataset_hash"]:
            raise ValueError("Prepared manifest identity mismatch; dataset changed without a new hash.")
    for field in ["audit", "preparation_provenance", "raster_exclusions"]:
        if manifest.get(field + "_file") and sha256_file(_resolve(directory, manifest[field + "_file"])) != manifest.get(field + "_sha256"):
            raise ValueError("Changed preparation provenance: " + field)
    required = ["train", "validation", "calibration"]
    for name in required + (["test", "square_diagnostic"] if include_tests else []):
        entry = manifest["splits"][name]
        for kind in ["images", "labels", "metadata"]:
            path = _resolve(directory, entry[kind + "_file"])
            expected = _file_hash(entry, kind)
            if not expected or sha256_file(path) != expected:
                raise ValueError(f"{name}/{kind} checksum mismatch or missing checksum.")
        images = np.load(_resolve(directory, entry["images_file"]), mmap_mode="r", allow_pickle=False)
        labels = np.load(_resolve(directory, entry["labels_file"]), mmap_mode="r", allow_pickle=False)
        if images.dtype != np.uint8 or images.shape != (entry["count"], 64, 64) or labels.shape != (entry["count"],) or labels.dtype != np.int64:
            raise ValueError(f"Invalid cache shapes or dtypes in {name}.")
        if len(labels) and (int(labels.min()) < 0 or int(labels.max()) > 7):
            raise ValueError("Labels out of range.")
    for key in ["source_manifest", "allowlist"]:
        filename = manifest.get(key + "_file")
        expected = manifest.get(key + "_sha256") or manifest.get(key + "_file_sha256")
        if not filename or not expected or sha256_file(_resolve(directory, filename)) != expected:
            raise ValueError(f"Missing or changed {key} provenance.")
    return manifest


def _load_split(directory, manifest, split):
    entry = manifest["splits"][split]
    images = np.load(_resolve(directory, entry["images_file"]), mmap_mode="r", allow_pickle=False)
    labels = np.load(_resolve(directory, entry["labels_file"]), mmap_mode="r", allow_pickle=False)
    return images, labels


def _load_metadata(directory, manifest, split):
    entry = manifest["splits"][split]
    with _resolve(directory, entry["metadata_file"]).open() as stream:
        rows = []
        for line in stream:
            if not line.strip():
                continue
            row = json.loads(line)
            # Training sampling needs no vector paths or geometric features.
            # Drop them immediately rather than retain a >1GB Python object
            # graph alongside the memory-mapped uint8 image cache.
            rows.append({k: row[k] for k in ["sample_id", "label", "variant", "source_role"] if k in row})
    if len(rows) != entry["count"]:
        raise ValueError("Metadata/cache count mismatch.")
    return rows


class BalancedCyclingSampler:
    """Equal classes; Frost 45/45/10% six/eight/X; equal Crystal origins.

    Each stratum cycles through a shuffled queue before reshuffling. This avoids
    replacement sampling that can ignore many common-class originals across the
    run. Epoch length is N_train draws; rare strata necessarily repeat.
    """
    def __init__(self, metadata, seed=42):
        self.rng = np.random.default_rng(seed)
        self.groups = {}
        other_frost = []
        for index, row in enumerate(metadata):
            label = int(row["label"])
            subgroup = row.get("variant", "other") if label == 4 else row.get("source_role", "native") if label == 7 else "all"
            if label == 4 and subgroup not in ["six_spoke", "eight_spoke", "reduced_x"]:
                other_frost.append(index)
                continue
            self.groups.setdefault((label, subgroup), []).append(index)
        frost_main = [k for k in self.groups if k[0] == 4 and k[1] in ["six_spoke", "eight_spoke"]]
        for index in other_frost:
            options = frost_main or [k for k in self.groups if k[0] == 4]
            if not options:
                raise ValueError("Frost needs at least one known accepted variant.")
            # The tiny residual pool is folded into a main queue; it must not
            # become an equally weighted stratum repeated thousands of times.
            key = min(options, key=lambda k: (len(self.groups[k]), k))
            self.groups[key].append(index)
        if {k[0] for k in self.groups} != set(range(8)):
            raise ValueError("Every label needs at least one training original.")
        self.keys = sorted(self.groups)
        self.queues = {k: self.rng.permutation(v).tolist() for k, v in self.groups.items()}
        self.positions = {k: 0 for k in self.keys}
        self.group_positions = {label: 0 for label in range(8)}
        self.schedules = {}
        for label in range(8):
            options = [k for k in self.keys if k[0] == label]
            if label == 4:
                principal = [k for k in options if k[1] in ["six_spoke", "eight_spoke"]]
                x = next((k for k in options if k[1] == "reduced_x"), None)
                if principal and x:
                    # Eighteen interleaved main exposures plus two X exposures.
                    main = [principal[i % len(principal)] for i in range(18)]
                    options = main[:9] + [x] + main[9:] + [x]
                elif principal:
                    options = principal
            self.schedules[label] = options
        self.class_position = 0
        self.class_order = self.rng.permutation(8).tolist()
        self.seen = np.zeros(len(metadata), dtype=bool)

    def draw(self, count):
        result = []
        for _ in range(count):
            if self.class_position == 8:
                self.class_order = self.rng.permutation(8).tolist()
                self.class_position = 0
            label = self.class_order[self.class_position]
            self.class_position += 1
            options = self.schedules[label]
            key = options[self.group_positions[label] % len(options)]
            self.group_positions[label] += 1
            if self.positions[key] == len(self.queues[key]):
                self.queues[key] = self.rng.permutation(self.groups[key]).tolist()
                self.positions[key] = 0
            index = self.queues[key][self.positions[key]]
            self.positions[key] += 1
            self.seen[index] = True
            result.append(index)
        return np.array(result, dtype=np.int64)

    def state_dict(self):
        return copy.deepcopy({"keys": [list(k) for k in self.keys], "queues": [self.queues[k] for k in self.keys],
                "positions": [self.positions[k] for k in self.keys], "group_positions": self.group_positions,
                "class_position": self.class_position, "class_order": self.class_order,
                "rng": copy.deepcopy(self.rng.bit_generator.state), "seen": np.flatnonzero(self.seen).tolist()})

    def load_state_dict(self, state):
        if state["keys"] != [list(k) for k in self.keys]:
            raise ValueError("Sampler strata differ from the checkpoint.")
        self.queues = {k: list(q) for k, q in zip(self.keys, state["queues"])}
        self.positions = {k: int(p) for k, p in zip(self.keys, state["positions"])}
        self.group_positions = {int(k): int(v) for k, v in state["group_positions"].items()}
        self.class_position = state["class_position"]
        self.class_order = state["class_order"]
        self.rng.bit_generator.state = copy.deepcopy(state["rng"])
        self.seen[:] = False
        self.seen[state["seen"]] = True


def seed_all(seed):
    random.seed(seed)
    np.random.seed(seed)
    torch.manual_seed(seed)
    if torch.cuda.is_available():
        torch.cuda.manual_seed_all(seed)
    torch.backends.cudnn.benchmark = False
    torch.backends.cudnn.deterministic = True


def capture_rng():
    state = np.random.get_state()
    return {"python": random.getstate(), "numpy": [state[0], state[1].tolist(), state[2], state[3], state[4]],
            "torch": torch.get_rng_state(), "cuda": torch.cuda.get_rng_state_all() if torch.cuda.is_available() else []}


def restore_rng(state):
    random.setstate(state["python"])
    n = state["numpy"]
    np.random.set_state((n[0], np.array(n[1], dtype=np.uint32), n[2], n[3], n[4]))
    torch.set_rng_state(state["torch"].cpu())
    if state["cuda"]:
        if not torch.cuda.is_available():
            raise ValueError("A CUDA training checkpoint needs CUDA to resume training.")
        torch.cuda.set_rng_state_all([s.cpu() for s in state["cuda"]])


def _actual_ink_warp(images, angle, stretch_x, scale_jitter, shift_x, shift_y, gamma):
    """Fit projected occupied pixels, not corners of their surrounding rectangle.

    angle is radians; shifts are output pixels. All parameter vectors are N.
    One final bilinear warp preserves pen-up gaps. Raster stroke thickness is
    transformed too: this is a measured approximation to fixed-width vector
    rendering, not exact renderer parity. Float32 temporaries are O(N*64*64).
    """
    if images.ndim != 4 or images.shape[1:] != (1, 64, 64):
        raise ValueError("Expected N,1,64,64 images.")
    n, device = images.shape[0], images.device
    if not n:
        return images.clone()
    image = images.to(dtype=torch.float32)
    cosine, sine = angle.cos(), angle.sin()
    # Work around pixel centre31.5; forward transform is stretch then rotate.
    xx = torch.arange(64, device=device, dtype=torch.float32).reshape(1, 1, 64) - 31.5
    yy = torch.arange(64, device=device, dtype=torch.float32).reshape(1, 64, 1) - 31.5
    c, sn, sx = [v.reshape(n, 1, 1) for v in (cosine, sine, stretch_x)]
    rx = c * sx * xx - sn * yy
    ry = sn * sx * xx + c * yy
    support = image[:, 0] > 0
    core = image[:, 0] > .2
    # Faint/empty engineering inputs remain defined; no geometry is invented.
    has_core = core.any(dim=(1, 2))
    core = torch.where(has_core[:, None, None], core, support)
    has_ink = support.any(dim=(1, 2))

    def bounds(coordinate, mask):
        lo = coordinate.masked_fill(~mask, float("inf")).amin(dim=(1, 2))
        hi = coordinate.masked_fill(~mask, -float("inf")).amax(dim=(1, 2))
        return torch.where(has_ink, lo, 0), torch.where(has_ink, hi, 0)

    xlo, xhi = bounds(rx, core)
    ylo, yhi = bounds(ry, core)
    cx, cy = (xlo + xhi) / 2, (ylo + yhi) / 2
    # Vector contract fits a50px centreline plus approximately3px visible
    # antialiased width. Inclusive core-pixel extent therefore targets53px.
    span = torch.maximum(xhi - xlo + 1, yhi - ylo + 1).clamp(min=1)
    gain = 53.0 * scale_jitter / span
    axlo, axhi = bounds(rx, support)
    aylo, ayhi = bounds(ry, support)
    # Include the full bilinear footprint of every nonzero input pixel.
    padx = cosine.abs() * stretch_x + sine.abs()
    pady = sine.abs() * stretch_x + cosine.abs()
    radius_x = torch.maximum(cx - axlo, axhi - cx) + padx
    radius_y = torch.maximum(cy - aylo, ayhi - cy) + pady
    # 1.5px minimum output border, even at the allowed +/-2px translation.
    safe_x = (30.0 - shift_x.abs()).clamp(min=1) / radius_x.clamp(min=1)
    safe_y = (30.0 - shift_y.abs()).clamp(min=1) / radius_y.clamp(min=1)
    gain = torch.minimum(gain, torch.minimum(safe_x, safe_y))
    inv = gain.reciprocal()
    ratio = 64.0 / 96.0
    theta = torch.zeros(n, 2, 3, device=device, dtype=torch.float32)
    theta[:, 0, 0] = cosine * ratio * inv / stretch_x
    theta[:, 0, 1] = sine * ratio * inv / stretch_x
    theta[:, 1, 0] = -sine * ratio * inv
    theta[:, 1, 1] = cosine * ratio * inv
    # Undo rotated core-bbox centring and output translation in pixel units.
    ux, uy = cx - shift_x * inv, cy - shift_y * inv
    theta[:, 0, 2] = (cosine * ux + sine * uy) / stretch_x / 48.0
    theta[:, 1, 2] = (-sine * ux + cosine * uy) / 48.0
    padded = F.pad(image, (16, 16, 16, 16))
    grid = F.affine_grid(theta, image.shape, align_corners=False)
    result = F.grid_sample(padded, grid, mode="bilinear", padding_mode="zeros", align_corners=False)
    return result.clamp(0, 1).pow(gamma.reshape(n, 1, 1, 1))


def augment_batch(images, labels):
    """Full-angle actual-ink fitting; same dataset/recipe, new implementation ID.

    Neutral size is approximately the inference renderer's visible ink extent.
    Small deliberate size/translation variation, Fireball-only mild oval stretch
    and antialias gamma variation retain the previously approved ranges.
    """
    if images.ndim != 4 or images.shape[1:] != (1, 64, 64):
        raise ValueError("Expected N,1,64,64 images.")
    n, device = images.shape[0], images.device
    angle = torch.rand(n, device=device) * (2 * math.pi)
    oval_ratio = .8 + .45 * torch.rand(n, device=device)
    stretch_x = torch.where(labels == 5, oval_ratio, torch.ones_like(oval_ratio))
    scale = .9 + .18 * torch.rand(n, device=device)
    shift_x = torch.rand(n, device=device) * 4 - 2
    shift_y = torch.rand(n, device=device) * 4 - 2
    gamma = .9 + .2 * torch.rand(n, device=device)
    return _actual_ink_warp(images, angle, stretch_x, scale, shift_x, shift_y, gamma)


def _batch(images, labels, indices, device):
    x = torch.from_numpy(np.array(images[indices], copy=True)).unsqueeze(1).to(device=device, dtype=torch.float32) / 255.0
    y = torch.from_numpy(np.array(labels[indices], copy=True)).to(device=device, dtype=torch.long)
    return x, y


def validation_metrics(model, images, labels, batch_size=128, device="cpu"):
    model.eval()
    confusion = np.zeros((8, 8), dtype=np.int64)
    loss_sum = 0.0
    with torch.inference_mode():
        for start in range(0, len(labels), batch_size):
            ids = np.arange(start, min(start + batch_size, len(labels)))
            x, y = _batch(images, labels, ids, device)
            logits = model(x)
            if not torch.isfinite(logits).all():
                raise FloatingPointError("Non-finite validation output.")
            loss_sum += F.cross_entropy(logits, y, reduction="sum").item()
            prediction = logits.argmax(1).cpu().numpy()
            np.add.at(confusion, (np.array(labels[ids]), prediction), 1)
    tp = confusion.diagonal().astype(float)
    denom = confusion.sum(0) + confusion.sum(1)
    f1 = np.divide(2 * tp, denom, out=np.zeros(8), where=denom > 0)
    return {"macro_f1": float(f1.mean()), "accuracy": float(tp.sum() / max(1, len(labels))),
            "loss": loss_sum / max(1, len(labels)), "confusion": confusion.tolist(), "count": len(labels)}


def _runtime_versions():
    return {"python": platform.python_version(), "torch": str(torch.__version__), "numpy": str(np.__version__),
            "platform": platform.platform(), "cuda_runtime": torch.version.cuda,
            "device": torch.cuda.get_device_name(0) if torch.cuda.is_available() else "CPU"}


def training_identity(manifest, config):
    # Implementation bytes prevent a changed augmentation/sampler silently
    # resuming the same run. Evaluation code may evolve independently.
    code_hash = canonical_hash({name: sha256_file(Path(__file__).parent / name) for name in ["model.py", "training.py"]})
    return {"mapping_revision": "eight-spells-v2", "labels": LABELS, "architecture": ARCHITECTURE,
            "dataset_hash": manifest["dataset_hash"], "config": config,
            "preprocess": manifest["preprocess"], "augmentation_version": AUGMENTATION_VERSION,
            "training_code_hash": code_hash}


def _checkpoint_payload(model, optimizer, sampler, identity, epoch, global_step, best_metric, bad_epochs, history, run_id):
    return {"schema_version": CHECKPOINT_SCHEMA, "identity": identity, "run_id": run_id,
            "completed_epoch": epoch, "global_step": global_step, "best_metric": best_metric,
            "bad_epochs": bad_epochs, "history": history, "model_state": copy.deepcopy(model.state_dict()),
            "optimizer_state": copy.deepcopy(optimizer.state_dict()), "sampler_state": sampler.state_dict(),
            "rng_state": capture_rng(), "versions": _runtime_versions()}


def save_checkpoint(run_dir, payload, is_best=False):
    """Copy unique checkpoint bytes, read back, commit descriptor, then pointer.

    No assumption that Drive rename is atomic. Recovery scans committed
    descriptors, so a torn latest.json does not lose the verified checkpoint.
    Keeps the latest two verified recoveries and the best checkpoint.
    """
    directory = Path(run_dir)
    directory.mkdir(parents=True, exist_ok=True)
    stem = f"checkpoint-epoch-{payload['completed_epoch']:03d}-{uuid.uuid4().hex[:12]}"
    with tempfile.TemporaryDirectory(prefix="spellcnn-checkpoint-") as temp:
        local = Path(temp) / (stem + ".pt")
        torch.save(payload, local)
        expected = sha256_file(local)
        destination = directory / local.name
        shutil.copyfile(local, destination)
        if sha256_file(destination) != expected:
            raise OSError("Persistent checkpoint read-back checksum mismatch.")
    descriptor = {"schema_version": CHECKPOINT_SCHEMA, "file": destination.name, "sha256": expected,
                  "completed_epoch": payload["completed_epoch"], "run_id": payload["run_id"],
                  "identity_hash": canonical_hash(payload["identity"]), "is_best": bool(is_best)}
    text = json.dumps(descriptor, sort_keys=True, indent=2) + "\n"
    marker = directory / (stem + ".json")
    marker.write_text(text)
    if json.loads(marker.read_text()) != descriptor:
        raise OSError("Persistent checkpoint descriptor read-back failed.")
    (directory / "latest.json").write_text(text)
    if is_best:
        (directory / "best.json").write_text(text)
    # Discover first; prune only fully committed previous files, never failed
    # writes or unrelated files. A best descriptor protects an older model.
    valid = _verified_descriptors(directory)
    keep = {d["file"] for d in valid[:2]}
    bests = [d for d in valid if d.get("is_best")]
    if bests:
        keep.add(bests[0]["file"])
    for desc in valid:
        if desc["file"] not in keep:
            (directory / desc["file"]).unlink(missing_ok=True)
            (directory / (Path(desc["file"]).stem + ".json")).unlink(missing_ok=True)
    return descriptor


def _verified_descriptors(directory):
    result = []
    for path in Path(directory).glob("checkpoint-epoch-*.json"):
        try:
            item = json.loads(path.read_text())
            data = _resolve(directory, item["file"])
            if item.get("schema_version") == CHECKPOINT_SCHEMA and sha256_file(data) == item["sha256"]:
                result.append(item)
        except (OSError, ValueError, KeyError, TypeError):
            continue
    return sorted(result, key=lambda x: (x["completed_epoch"], x["file"]), reverse=True)


def _load_checkpoint(run_dir, identity=None, best=False):
    choices = _verified_descriptors(run_dir)
    if best:
        choices = [d for d in choices if d.get("is_best")]
    if not choices:
        raise FileNotFoundError("No verified best checkpoint." if best else "No verified recovery checkpoint.")
    descriptor = choices[0]
    # All checkpoint fields are tensors or simple Python containers. No
    # unrestricted pickle loading or external third-party checkpoint is used.
    payload = torch.load(_resolve(run_dir, descriptor["file"]), map_location="cpu", weights_only=True)
    if payload.get("schema_version") != CHECKPOINT_SCHEMA or canonical_hash(payload["identity"]) != descriptor["identity_hash"]:
        raise ValueError("Checkpoint identity corrupted.")
    if identity is not None and payload["identity"] != identity:
        raise ValueError("Run/config/dataset/implementation changed; cannot resume this run.")
    return payload, descriptor


def load_best_model(run_dir, prepared_dir, device="cpu"):
    manifest = verify_prepared(prepared_dir)
    payload, descriptor = _load_checkpoint(run_dir, best=True)
    identity = payload["identity"]
    if identity["dataset_hash"] != manifest["dataset_hash"] or identity["labels"] != LABELS or identity["architecture"] != ARCHITECTURE:
        raise ValueError("Best checkpoint does not match this frozen dataset/architecture.")
    model = SpellCNN().to(device)
    model.load_state_dict(payload["model_state"])
    model.eval()
    return model, {**identity, "model_sha256": descriptor["sha256"], "checkpoint_file": descriptor["file"],
                   "completed_epoch": payload["completed_epoch"], "run_id": payload["run_id"],
                   "history": payload["history"], "versions": payload["versions"]}


def require_supported_cuda():
    """Fail before a final run if this pinned wheel cannot target its GPU."""
    if not torch.cuda.is_available():
        raise RuntimeError("No CUDA GPU available. This function never silently starts long CPU training.")
    actual = torch.cuda.get_device_capability()
    compiled = []
    for arch in torch.cuda.get_arch_list():
        if arch.startswith("sm_") and arch[3:].isdigit():
            number = int(arch[3:])
            compiled.append((number // 10, number % 10))
    if not compiled or actual < min(compiled) or actual[0] > max(compiled)[0]:
        raise RuntimeError(
            f"Assigned GPU capability {actual} is outside this pinned torch wheel's supported architectures "
            f"{torch.cuda.get_arch_list()}. Stop before training and use a supported free GPU/runtime; "
            "do not pay for a fallback or silently start full CPU training.")
    return {"capability": list(actual), "compiled_architectures": torch.cuda.get_arch_list()}


def train(prepared_dir, run_dir, config, *, allow_gpu_training=False, persistent_storage_confirmed=False, resume=True):
    """Start/resume exactly one authorized CUDA run. Defaults never train."""
    if not allow_gpu_training:
        raise PermissionError("GPU training is disabled. Explicitly enable it only when ready to train.")
    require_supported_cuda()
    if not persistent_storage_confirmed:
        raise ValueError("Mount/verify persistent checkpoint storage first.")
    directory = Path(run_dir).resolve()
    if str(directory).startswith("/content/") and not str(directory).startswith("/content/drive/"):
        raise ValueError("/content is ephemeral; checkpoint directory must be persistent.")
    if config.get("seed") != 42 or not 1 <= config.get("max_epochs", 0) <= 15:
        raise ValueError("The approved run has seed42 and at most15 epochs.")
    manifest = verify_prepared(prepared_dir)
    if manifest.get("config") and config != manifest["config"]:
        raise ValueError("Training recipe differs from the dataset's frozen config.")
    identity = training_identity(manifest, config)
    directory.mkdir(parents=True, exist_ok=True)
    # Reject stale files rather than overwrite a different or damaged run.
    existing = _verified_descriptors(directory)
    if not existing and any(directory.iterdir()):
        raise ValueError("Run directory is not empty and has no verified checkpoint; investigate before training.")
    if existing and not resume:
        raise ValueError("This run already exists; resume it rather than restart weights.")
    if (directory / "completion.json").exists():
        done = json.loads((directory / "completion.json").read_text())
        if done.get("identity_hash") != canonical_hash(identity):
            raise ValueError("Completed run identity differs.")
        print("This run already completed; no additional training started.")
        return done
    seed_all(config["seed"])
    device = torch.device("cuda")
    model = SpellCNN().to(device)
    optimizer = torch.optim.AdamW(model.parameters(), lr=config["learning_rate"], weight_decay=config["weight_decay"])
    metadata = _load_metadata(prepared_dir, manifest, "train")
    sampler = BalancedCyclingSampler(metadata, config["seed"])
    train_images, train_labels = _load_split(prepared_dir, manifest, "train")
    val_images, val_labels = _load_split(prepared_dir, manifest, "validation")
    epoch = global_step = bad_epochs = 0
    best_metric, history, run_id = -1.0, [], str(uuid.uuid4())
    if existing:
        payload, _ = _load_checkpoint(directory, identity)
        model.load_state_dict(payload["model_state"])
        optimizer.load_state_dict(payload["optimizer_state"])
        for state in optimizer.state.values():
            for key, value in state.items():
                if torch.is_tensor(value):
                    state[key] = value.to(device)
        sampler.load_state_dict(payload["sampler_state"])
        epoch, global_step, best_metric, bad_epochs, history, run_id = (payload[k] for k in ["completed_epoch", "global_step", "best_metric", "bad_epochs", "history", "run_id"])
        restore_rng(payload["rng_state"])
        print(f"Resuming run {run_id} after completed epoch {epoch}; unfinished work is replayed.")
    else:
        initial = _checkpoint_payload(model, optimizer, sampler, identity, 0, 0, -1.0, 0, [], run_id)
        save_checkpoint(directory, initial)
    batch_size = config["batch_size"]
    for current in range(epoch + 1, config["max_epochs"] + 1):
        if bad_epochs >= config["patience"]:
            break
        started = time.perf_counter()
        indices = sampler.draw(len(train_labels))
        epoch_unique = len(np.unique(indices))
        model.train()
        total_loss = 0.0
        for start in range(0, len(indices), batch_size):
            ids = indices[start:start + batch_size]
            x, y = _batch(train_images, train_labels, ids, device)
            x = augment_batch(x, y)
            optimizer.zero_grad(set_to_none=True)
            logits = model(x)
            loss = F.cross_entropy(logits, y)
            if not torch.isfinite(loss):
                raise FloatingPointError("Non-finite loss; stop and resume only after diagnosis.")
            loss.backward()
            if not all(p.grad is None or torch.isfinite(p.grad).all() for p in model.parameters()):
                raise FloatingPointError("Non-finite gradient.")
            optimizer.step()
            total_loss += loss.item() * len(ids)
            global_step += 1
            if start == batch_size * 10:
                elapsed = time.perf_counter() - started
                print(f"Epoch {current}: first11 batches retained; observed {start + len(ids)} draws in {elapsed:.1f}s.", flush=True)
        metric = validation_metrics(model, val_images, val_labels, batch_size, device)
        improved = metric["macro_f1"] > best_metric + 1e-8
        best_metric = max(best_metric, metric["macro_f1"])
        bad_epochs = 0 if improved else bad_epochs + 1
        draw_counts = np.bincount(np.array(train_labels)[indices], minlength=8).tolist()
        group_counts = {}
        for i in indices:
            row = metadata[int(i)]
            if row["label"] in [4, 7]:
                key = f"{row['label']}:{row.get('variant','other') if row['label']==4 else row.get('source_role','native')}"
                group_counts[key] = group_counts.get(key, 0) + 1
        record = {"epoch": current, "training_loss": total_loss / len(indices), "validation": metric,
                  "draw_count": len(indices), "unique_this_epoch": epoch_unique,
                  "unique_cumulative": int(sampler.seen.sum()), "original_training_count": len(train_labels),
                  "class_draw_counts": draw_counts, "special_group_draw_counts": group_counts,
                  "seconds_before_checkpoint": time.perf_counter() - started}
        history.append(record)
        payload = _checkpoint_payload(model, optimizer, sampler, identity, current, global_step, best_metric, bad_epochs, history, run_id)
        save_started = time.perf_counter()
        descriptor = save_checkpoint(directory, payload, is_best=improved)
        print(f"Epoch {current}: validation macroF1={metric['macro_f1']:.4f}; {epoch_unique}/{len(indices)} unique this epoch; checkpoint verified in {time.perf_counter()-save_started:.1f}s.", flush=True)
    done = {"schema_version": "spellcnn-run-completion/1", "run_id": run_id, "identity_hash": canonical_hash(identity),
            "completed_epoch": history[-1]["epoch"] if history else epoch,
            "reason": "early_stopping" if bad_epochs >= config["patience"] else "max_epochs",
            "best_validation_macro_f1": best_metric, "history": history, "versions": _runtime_versions(),
            "coverage_note": "Balanced cyclic strata improve coverage; scarce styles repeat. See cumulative unique counts. CUDA grid_sample backward may be nondeterministic; cross-hardware bitwise equality is not promised."}
    text = json.dumps(done, indent=2, allow_nan=False) + "\n"
    (directory / "completion.json").write_text(text)
    if json.loads((directory / "completion.json").read_text()) != done:
        raise OSError("Completion record persistent read-back failed.")
    return done


def smoke_check(prepared_dir, output_dir):
    """At most two tiny CPU updates, then verified replay; not an experiment."""
    manifest = verify_prepared(prepared_dir)
    output = Path(output_dir)
    output.mkdir(parents=True, exist_ok=True)
    seed_all(42)
    model = SpellCNN().cpu()
    assert sum(p.numel() for p in model.parameters()) == 89416
    optimizer = torch.optim.AdamW(model.parameters(), lr=0.001, weight_decay=0.0001)
    metadata = _load_metadata(prepared_dir, manifest, "train")
    sampler = BalancedCyclingSampler(metadata, 42)
    images, labels = _load_split(prepared_dir, manifest, "train")
    ids = sampler.draw(8)
    x, y = _batch(images, labels, ids, "cpu")
    optimizer.zero_grad(set_to_none=True)
    loss = F.cross_entropy(model(augment_batch(x, y)), y)
    loss.backward()
    assert torch.isfinite(loss) and all(p.grad is None or torch.isfinite(p.grad).all() for p in model.parameters())
    optimizer.step()
    identity = training_identity(manifest, manifest.get("config", {"seed": 42}))
    payload = _checkpoint_payload(model, optimizer, sampler, identity, 0, 1, -1.0, 0, [], "cpu-engineering-only")
    descriptor = save_checkpoint(output, payload, is_best=True)
    expected_ids = sampler.draw(8)
    next_x, next_y = _batch(images, labels, expected_ids, "cpu")
    optimizer.zero_grad(set_to_none=True)
    second_loss = F.cross_entropy(model(augment_batch(next_x, next_y)), next_y)
    second_loss.backward()
    optimizer.step()
    expected_weights = {k: v.clone() for k, v in model.state_dict().items()}
    recovered, _ = _load_checkpoint(output, identity)
    restored = SpellCNN().cpu()
    restored.load_state_dict(recovered["model_state"])
    restored_optimizer = torch.optim.AdamW(restored.parameters(), lr=0.001, weight_decay=0.0001)
    restored_optimizer.load_state_dict(recovered["optimizer_state"])
    restored_sampler = BalancedCyclingSampler(metadata, 42)
    restored_sampler.load_state_dict(recovered["sampler_state"])
    restore_rng(recovered["rng_state"])
    replay_ids = restored_sampler.draw(8)
    assert np.array_equal(expected_ids, replay_ids)
    restored_optimizer.zero_grad(set_to_none=True)
    replay_loss = F.cross_entropy(restored(augment_batch(next_x, next_y)), next_y)
    replay_loss.backward()
    restored_optimizer.step()
    if not all(torch.equal(expected_weights[k], v) for k, v in restored.state_dict().items()):
        raise AssertionError("CPU checkpoint replay differs from uninterrupted continuation.")
    fingerprint = hashlib.sha256()
    for key, value in sorted(expected_weights.items()):
        fingerprint.update(key.encode())
        fingerprint.update(value.detach().cpu().numpy().tobytes())
    report = {"schema_version": "spellcnn-cpu-smoke/1", "device": "cpu", "parameters": 89416,
              "replayed_state_sha256": fingerprint.hexdigest(),
              "debugging_updates": 2, "replayed_updates": 1, "finite_loss_and_gradients": True,
              "checkpoint_readback_sha256": descriptor["sha256"], "exact_cpu_replay": True,
              "dataset_hash": manifest["dataset_hash"], "accuracy_claim": "None: throwaway engineering smoke only."}
    (output / "smoke-report.json").write_text(json.dumps(report, indent=2) + "\n")
    return report
