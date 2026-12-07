# Drawing recognition: training background and Java integration

Omer Sheaffer's contribution includes preparing the spell dataset, training the
recognizer, investigating its rotation behavior, and connecting its exported model
to the Java drawing/casting system. The Python code is supporting material for the
existing Java feature. This document describes that feature; it does not retrain,
replace or retune the shipped model.

The [research report](training-report.pdf) gives the fuller dataset investigation,
rotation correction and historical evaluation results.

## How the model fits into the game

The trained model runs locally through ONNX Runtime's Java API. Players do not
need Python, Colab, a GPU or a recognition server. The existing model is
[`spellbound.onnx`](../src/main/resources/recognition/spellbound.onnx), with its label
mapping and frozen rejection settings in
[`recognition-config.json`](../src/main/resources/recognition/recognition-config.json).

1. [Drawing capture](../src/main/java/use_case/prepare_spell/DrawingCaptureInteractor.java)
   produces a submitted gesture. Its strokes and captured world aim are carried
   by [DrawingSubmission](../src/main/java/use_case/prepare_spell/DrawingSubmission.java).
2. [RecognitionInteractor](../src/main/java/use_case/prepare_spell/RecognitionInteractor.java)
   calls its own `Model` interface, whose `predict` method accepts a drawing and
   returns an accepted spell ID or an empty result for redraw.
3. [OnnxSpellRecognizer](../src/main/java/data_access/recognition/OnnxSpellRecognizer.java)
   implements that interface. It renders the paths, normalizes the pixels, loads
   and reuses the bundled CPU inference session, and applies the frozen policy.
4. The interactor distinguishes `CAST`, `REDRAW`, `UNAVAILABLE` and `FAILED`.
   Recognition alone does not make an unavailable spell castable. Inference
   failures become a failed outcome rather than escaping into the view.
5. [RecognitionPresenter](../src/main/java/interface_adapter/drawing/RecognitionPresenter.java)
   sends the outcome back to the UI executor and routes accepted casts into the
   game. [DrawingFeature](../src/main/java/app/DrawingFeature.java) wires the
   concrete adapters and owns the delivery worker, keeping inference off Swing's
   event thread.

This follows dependency inversion: the use case owns the recognition interface;
ONNX Runtime, resource loading and rendering remain in the outer adapter. The
interactor can be tested with a fake model without loading ONNX or Swing. A later
model can replace the resource/adapter details without changing the use-case
interface, but still needs compatible labels, preprocessing, policy and tests.

## Input contract and acceptance

All strokes share one bounding box. Preprocessing preserves aspect ratio, fits
its longest geometric span to 50 pixels, centres it in a 64x64 canvas, and renders
2-pixel rounded white strokes on black using 4x supersampling. Pen lifts stay
separate: the system does not connect strokes or auto-close a missing arc.
[VectorRaster](../src/main/java/data_access/recognition/VectorRaster.java) supplies
the raster used for inference.

The input is float32 `[N,1,64,64]`, normalized by dividing pixel values by 255.
The output is eight raw logits. [FrozenPolicy](../src/main/java/data_access/recognition/FrozenPolicy.java)
applies softmax confidence and top-two margin thresholds; predicted Fireballs
also undergo original-path geometry checks. A failed check requests redraw;
there is no second-choice fallback cast. Training rotations and square-derived
examples are not transformations applied to a real drawing during gameplay.

![Java decision flow from illustrative logits to an accepted spell](figures/logits-to-spell.png)

*Illustrative logits with the deployed policy thresholds. Softmax confidence
measures relative preference among the eight spell classes; it is not the
probability that the drawing is valid. Spell availability is checked separately
before casting.*

## Training background and architecture

The eight labels are Chain Lightning, Starburst, Whirlwind, Toxic Spore, Frost
Lock, Fireball, Arcane Slash and Crystal Burst. Their public source categories
are respectively zigzag, star, tornado, mushroom, snowflake, circle, line and
simple diamond outlines, with derived squares supplementing Crystal Burst.

Compatibility screening, bounded visual checks and duplicate removal selected
195,796 public originals: 156,633 for training, 8,913 for validation, 8,911 for
calibration, 17,733 for native source testing and 3,606 for a separate square
diagnostic. Square supplements were rotated 45 degrees and stretched vertically
by 1.5. They supplement training; they do not inflate native diamond validation.

The [model source](../training/spell-recognition/spellcnn/model.py) defines 89,416
parameters: three Conv3x3/ReLU/MaxPool blocks with 16, 32 and 64 channels, adaptive
average pooling to 4x4, then a 64-unit hidden layer, dropout 0.2 and eight logits.
The [training code](../training/spell-recognition/spellcnn/training.py) and
[configuration](../training/spell-recognition/config.json) preserve the corrected
implementation used for the MVP. It used balanced cyclic sampling, cross-entropy,
AdamW (learning rate 0.001, weight decay 0.0001), batch 128 and seed 42. The Colab
T4 run completed 15 epochs; validation macro F1 selected epoch 13. Verified
checkpoints supported recovery from session interruption. Versions are recorded
in [requirements.txt](../training/spell-recognition/requirements.txt).

![SpellCNN architecture from a 64x64 grayscale drawing to eight raw logits](figures/spellcnn-architecture.svg)

The corrected `actual-ink-fit-v2` augmentation fits occupied ink after rotation,
rather than fitting the rotated image rectangle and its empty corners. This fixed
a strong Crystal Burst size/rotation mismatch. Training also varies scale,
translation and raster gamma, with controlled Fireball oval stretching. Export
used ONNX opset 17 with named input `image` and output `logits`. Python was used
for training; the game consumes only the resulting ONNX artifact through Java.

## Evaluation and known limits

Historical raw accuracy was 99.43% on source validation and 217/236 (91.95%) on
valid team Development drawings. These are different data domains. With the frozen
rejection policy, those Development drawings produced 195 correct casts, one
wrong cast and 40 rejections. The native source test produced 16,838 correct casts,
nine wrong casts and 886 rejections out of 17,733 valid drawings.

Whirlwind remained the main limitation: 15/30 Development drawings had the right
raw prediction, and only 3/30 became correct casts under the frozen policy.
Whirlwind improvements were deferred until after the MVP. The small Development
set was used for engineering/calibration, not independent final player testing;
it cannot establish general gameplay accuracy or an invalid false-accept bound.

[VectorParityTest](../src/test/java/data_access/recognition/VectorParityTest.java)
and [OnnxParityTest](../src/test/java/data_access/recognition/OnnxParityTest.java)
check public fixture rendering, logits and final decisions in Java. Fixture parity
checks integration consistency; it is not a player-accuracy benchmark.

## Publication scope and attribution

The included Python files are historical source for inspection. Importing them
does not train; `train()` requires explicit GPU-training and persistent-storage
opt-ins. The full prepared data, selection provenance, original checkpoint,
notebooks and private player samples are not included in this minimal package.
It is not a complete public reproduction bundle. The game already includes the
model, policy and public Java integration fixtures, so they are not duplicated.

Public data: [Google Creative Lab's Quick, Draw! Dataset](https://github.com/googlecreativelab/quickdraw-dataset),
licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
Spellbound applied filtering, duplicate removal, selection/splitting, rasterization,
rotation, scaling and square-to-diamond derivation. Retain the existing game/data
attribution; no endorsement is implied. No private drawings, reviews, participant
identifiers or per-person results are published.
