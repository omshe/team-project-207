"""The single approved eight-spell architecture; returns raw logits."""
from torch import nn

ARCHITECTURE = "spellcnn-16-32-64-avg4-fc64-v1"
LABELS = ["chain_lightning", "starburst", "whirlwind", "toxic_spore", "frost_lock", "fireball", "arcane_slash", "crystal_burst"]


class SpellCNN(nn.Module):
    def __init__(self):
        super().__init__()
        self.network = nn.Sequential(
            nn.Conv2d(1, 16, 3, padding=1), nn.ReLU(), nn.MaxPool2d(2),
            nn.Conv2d(16, 32, 3, padding=1), nn.ReLU(), nn.MaxPool2d(2),
            nn.Conv2d(32, 64, 3, padding=1), nn.ReLU(), nn.MaxPool2d(2),
            nn.AdaptiveAvgPool2d((4, 4)), nn.Flatten(),
            nn.Linear(1024, 64), nn.ReLU(), nn.Dropout(0.2), nn.Linear(64, 8),
        )

    def forward(self, image):
        return self.network(image)
