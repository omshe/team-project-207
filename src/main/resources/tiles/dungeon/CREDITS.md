# Dungeon tile credits

| File(s) | Source |
| --- | --- |
| `<ID>.png` (IDs 100-233 and 500-756) | Craftpix, *Free 2D Top-Down Pixel Dungeon Asset Pack*: tiles from its `Tiled_files` sheets, and decorations copied from its sample map `Dungeon1.tmx`. |

Licence: Craftpix free licence, <https://craftpix.net/file-licenses/>. The pack's own
`license.txt` only links to that page.

How the files were made: the map was carved out of solid rock, and each wall, shadow and
pool square uses the piece the sample map uses in the same surroundings. It was laid out in
layers of the pack's 16 x 16 px tiles (floor, shadow bands, walls, pools, wall decorations,
objects, lights). For each square, every layer was drawn into one image, scaled 2x to
32 x 32 px, and each distinct image got one ID. Torches, braziers and water use their first
animation frame. `maps/dungeon1.txt` places them, one ID per square, and its header says
which IDs are walkable (100-233) and which are blocked (500-756).
