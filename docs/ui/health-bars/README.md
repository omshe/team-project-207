# Health bars UI

Design: [Figma, "Health Bars" section](https://www.figma.com/design/C53MZjEjtwLLrS4qvOx2B2/2d-java-UI?node-id=3-108)

![Arena mock-up](arena-mockup.png)

## Player health (top-left)

A wooden panel holding the wizard's face, with a wooden bar running out of its right side. Red
fills the bar to show health.

| 100% | 75% | 50% | 25% | 0% |
| --- | --- | --- | --- | --- |
| ![](player-hud-100.png) | ![](player-hud-75.png) | ![](player-hud-50.png) | ![](player-hud-25.png) | ![](player-hud-0.png) |

- Size 336 x 96 px, placed at (12, 12). The wood is 4 screen px per art pixel; the face is 6.
- Layers, back to front, as (x, y, width x height) inside the HUD. The pieces are in
  `src/main/resources/ui/hud/`, already scaled, so draw them 1:1:
  1. `wood-bar-frame.png` at (80, 24), 256 x 44
  2. `wood-bar-trough.png` at (96, 32), 232 x 28
  3. `player-health-fill.png` at (100, 36), 224 x 20: draw only its left part, as wide as the
     fill width below (rows `#EE4049` 4 px, `#9E2A38` 12 px, `#90223F` 4 px)
  4. `wood-panel.png` at (0, 0), 96 x 96
  5. `wizard-face.png` at (9, 9), 78 x 78
- Fill width = 224 x health / maxHealth, rounded to a multiple of 4. Show at least 4 px while
  health is above 0, and nothing at 0.
- The "Wave N" heading moves down to y = 120 so it sits under the HUD.
- **Added (Aayaan, 2026-11-30, for review):** so the bar reads as an amount and not just a
  fraction:
  - **Segments:** a 2 px divider in `#1F1A1A` at about 60% opacity splits the fill area into one
    segment per point of max health, so each hit visibly removes one segment. Divider k sits at
    the fill width for health k (same rounding as above), so the fill always ends on a divider.
    Dividers are skipped when a segment would be narrower than 8 px (max health above 28).
  - **Number:** the exact health is written centred on the bar as `current / max` (for example
    `7 / 10`), in bold 14 px white with a 1 px `#1F1A1A` outline so it reads on both the red
    fill and the dark trough.

## Boss health (top-right)

**Added (Aayaan, 2026-12-03, for review).** While a boss is alive, its health is shown as a
mirror image of the player's HUD, so the two read as a pair.

![Boss HUD beside the player's: calm just after a hit from 17 to 13 (lost health still pale), and enraged at 6 / 20](boss-hud.png)

- Same pieces and sizes as the player's HUD, flipped left to right and placed 12 px from the
  top and right edges: `wood-panel.png` at x = screen width - 108, with `wood-bar-frame.png` and
  `wood-bar-trough.png` drawn mirrored so the bar runs out of the panel's left side (overlapping
  it by 16 px, as on the player's side).
- `werebear-face.png` (78 x 78) sits in the panel at (9, 9): a 13 x 13 crop of the werebear's
  first idle frame (sheet pixels x 46..58, y 40..52), scaled 6x like the wizard's face and
  mirrored so it faces the bar.
- `player-health-fill.png` is reused, but anchored at the panel: draw only its *right* part, as
  wide as the player's fill-width rule gives, so the bar drains away from the portrait. The
  outlined `current / max` text follows the player's rules.
- **No segment per point of health (changed 2026-12-03 after playtesting).** A boss has too
  much health for even segments: 20 into 224 px is 11.2 px each, which the 4 px grid turned into
  a visibly uneven mix of 8 and 12 px boxes, and the boss gains 5 health each time it returns.
  Instead, three 2 px dividers (same colour as the player's) mark the quarters, 56 px apart,
  which is on the grid whatever the boss's health.
- **Lost health:** after a hit, the stretch between the new fill and where the fill was is drawn
  with a pale copy of the fill (each channel 60% of the way to white, alpha kept). It holds for
  30 frames (0.5 s), restarting on each further hit, then drains at 3 px a frame down to the
  fill. Healing, or the boss returning with new maximum health, resets it.
- The boss's name is written under the bar in bold 16 px white with the same 1 px outline.
- Enraged: the fill is recoloured orange (same red, green added in proportion, blue halved, so
  its light and dark rows survive), the lost-health stretch is a pale copy of the orange, and the
  portrait is tinted red, like the boss itself.

## Enemy health (over each slime)

![Enemy bars at 100%, 66% and 33%](enemy-health-bars.png)

- As wide as the enemy's hitbox (56 px for a slime) and 6 px tall, with its bottom edge 2 px
  above the hitbox. Drawn at 1:1 in game pixels.
- Images in `src/main/resources/ui/hud/`:
  1. `enemy-health-bar-empty.png`, 56 x 6: the `#1F1A1A` outline around a `#4A1626` trough
  2. `enemy-health-bar-fill.png`, 54 x 4, at (1, 1) inside it: draw only its left part, as wide
     as the fill width below (`#EE4049` 1 px highlight over `#D8303C`)
- Fill width = 54 x health / maxHealth, at least 1 px while alive. Defeated enemies get no bar,
  and neither does a boss, whose health is already shown in the top-right corner.
- **Changed (Aayaan, 2026-11-30, for review):**
  - **Only damaged enemies get a bar.** At full health the bar adds no information and clutters
    the screen (1-health slimes, which die to any hit, never show one). It appears on the first
    hit that leaves the enemy alive.
  - **Segments:** a 1 px `#1F1A1A` divider splits the fill area into one segment per point of max
    health, at the fill width for each health value, so it shows how many hits are left.
    Dividers are skipped when a segment would be narrower than 3 px (max health above 18).

## Art credits

- Wood panel and bar: *Fantasy Pixel Art UI* by Oink55 (`panels/wood_panel.png`,
  `sliders/wood_slider_filled.png` and `sliders/wood_slider_empty.png`), resized without
  stretching their borders and scaled 4x. Its licence allows use and modification in a game but
  not redistributing the pack itself.
- Wizard face, werebear face and slime: the Tiny RPG Character pack already used in
  `src/main/resources/sprites` (see `CREDITS.md` there).
