# Dungeon tile credits

| File(s) | Source |
| --- | --- |
| `<ID>.png` (IDs 100-236 and 500-756) | Craftpix, *Free 2D Top-Down Pixel Dungeon Asset Pack*: tiles from its `Tiled_files` sheets, and decorations copied from its sample map `Dungeon1.tmx`. The pool banks, mirrored wall corners, and floor shading along partitions include adaptations of the original tiles. |
| Pool artwork (IDs 237-244 and 757-817) | Custom shoreline and water reflections using the dungeon palette. The shoreline variants retain stonework from the Craftpix shore tiles. |
| Wall edges (IDs 818-821) | Craftpix wall and partition variants with the adjacent floor shading. |
| Two-tile walls and corners (IDs 822-830) | Adapted from the Craftpix stone wall faces, capstones, and outlines. |
| Shaded wall corners (IDs 831-832) | Adapted from the Craftpix wall corners and floor shading. |

Licence: Craftpix free licence, <https://craftpix.net/file-licenses/>. The pack's own
`license.txt` only links to that page.

How the files were made: the map was carved out of solid rock, and each wall, shadow and
pool square uses the piece the sample map uses in the same surroundings. It was laid out in
layers of the pack's 16 x 16 px tiles (floor, shadow bands, walls, pools, wall decorations,
objects, lights). For each square, every layer was drawn into one image, scaled 2x to
32 x 32 px, and each distinct image got one ID. Wall torches use their first
animation frame. Each pool has a static water surface. `maps/dungeon1.txt` places the tiles,
one ID per square. IDs 100-244 are walkable and IDs 500-832 are blocked.
