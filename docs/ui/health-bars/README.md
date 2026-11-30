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

## Enemy health (over each slime)

![Enemy bars at 100%, 66% and 33%](enemy-health-bars.png)

- As wide as the enemy's hitbox (56 px for a slime) and 6 px tall, with its bottom edge 2 px
  above the hitbox. Drawn at 1:1 in game pixels.
- Images in `src/main/resources/ui/hud/`:
  1. `enemy-health-bar-empty.png`, 56 x 6: the `#1F1A1A` outline around a `#4A1626` trough
  2. `enemy-health-bar-fill.png`, 54 x 4, at (1, 1) inside it: draw only its left part, as wide
     as the fill width below (`#EE4049` 1 px highlight over `#D8303C`)
- Fill width = 54 x health / maxHealth, at least 1 px while alive. Defeated enemies get no bar.

## Art credits

- Wood panel and bar: *Fantasy Pixel Art UI* by Oink55 (`panels/wood_panel.png`,
  `sliders/wood_slider_filled.png` and `sliders/wood_slider_empty.png`), resized without
  stretching their borders and scaled 4x. Its licence allows use and modification in a game but
  not redistributing the pack itself.
- Wizard face and slime: the Tiny RPG Character pack already used in
  `src/main/resources/sprites` (see `CREDITS.md` there).
