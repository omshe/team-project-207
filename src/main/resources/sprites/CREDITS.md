# Sprite credits

| File(s) | Source |
| --- | --- |
| `enemy/slime/slime-idle.png`, `enemy/slime/slime-walk.png`, `enemy/slime/slime-death.png` | *Tiny RPG Character Asset Pack v1.03b – Full 20 Characters*, `Characters(100x100)/Slime/Slime/Slime-Idle.png`, `Slime-Walk.png` and `Slime-Death.png`, copied unchanged and renamed to lowercase. |
| `enemy/orc/armored-orc-idle.png`, `-walk.png`, `-attack.png`, `-death.png` | The same pack's `Characters(100x100)/Armored Orc/Armored Orc/Armored Orc-Idle.png`, `-Walk.png`, `-Attack01.png` (the axe swing) and `-Death.png`, copied unchanged and renamed to lowercase. |
| `enemy/skeleton-archer/skeleton-archer-idle.png`, `-walk.png`, `-attack.png`, `-death.png`, `enemy/skeleton-archer/arrow.png` | The same pack's `Characters(100x100)/Skeleton Archer/Skeleton Archer/Skeleton Archer-Idle.png`, `-Walk.png`, `-Attack.png`, `-Death.png` and `Skeleton Archer/Arrow(projectile)/Arrow03(32x32).png`, copied unchanged and renamed to lowercase. |
| `enemy/slime/slime-hurt.png`, `enemy/orc/armored-orc-hurt.png`, `enemy/skeleton-archer/skeleton-archer-hurt.png` | The same pack's `Slime-Hurt.png`, `Armored Orc-Hurt.png` and `Skeleton Archer-Hurt.png` (each in its character's plain, shadowless folder), copied unchanged and renamed to lowercase. Four frames with a built-in red flash, played once when a mob survives a hit. |
| `enemy/werebear/werebear-idle.png`, `-walk.png`, `-swipe.png`, `-combo.png`, `-slam.png`, `-hurt.png`, `-death.png` | The same pack's `Characters(100x100)/Werebear/Werebear/Werebear-Idle.png`, `-Walk.png`, `-Attack01.png` (claw swipe), `-Attack02.png` (two-hit combo), `-Attack03.png` (ground slam with spikes), `-Hurt.png` and `-Death.png`, copied unchanged and renamed after the move each one shows. |
| `effects/priest-heal-effect.png` | The same pack's `Characters(100x100)/Priest/Priest(Split Effects)/Priest-Heal_Effect.png`, copied unchanged and renamed to lowercase. Four 100 x 100 frames on the same grid as the wizard (the effect fills x 36..66, its ring sits around row 60), played once on the wizard after a wave-clear heal. |
| `effects/shield/shield.png`, `effects/shield/shield-flash.png` | The same pack's `Characters(100x100)/Knight Templar/Knight Templar/Knight Templar-Block.png`: the 7 x 8 shield cut from frame 4, and the white impact flash cut from frame 2, with the knight's own pixels removed. |
| `wizard/Wizard-*.png` | The same pack's Wizard character sheets (Idle, Walk, Attack01, Attack02, Hurt, DEATH). The game uses Idle and Walk so far. |

Licence: the asset pack was purchased by Jordan Lin for the team, and its art is used under
that purchase's licence. The downloaded pack itself contains no licence or credit file.

Sheet layout (measured from the files): each sheet is one row of 100 x 100 px frames (slime: six
for Idle and Walk, four for Death; wizard: six for Idle, eight for Walk). The wizard's body fills x 43..59 with its feet on
row 59; the game lines those up with the player's box. The
slime itself only fills about 28 x 17 px near the bottom middle of each frame; the rest is
transparent padding. The game measures that visible area when it loads the sheets and scales
it to the enemy's hitbox. The armored orc's idle and walk frames fill about 25 x 21 px (six
idle, eight walk, seven attack, four death frames); its 50 x 42 hitbox is exactly 2x. The
skeleton archer's fill about 21 x 23 px (six idle, eight walk, nine attack, four death); its
42 x 46 hitbox is exactly 2x. The arrow is a single 32 x 32 frame pointing right (visible part
20 x 7 px), drawn at 1.5x and rotated to its flight direction.
