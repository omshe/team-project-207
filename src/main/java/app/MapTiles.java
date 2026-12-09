package app;

import entity.BasicTileType;
import entity.DirtTileType;
import entity.TileType;
import entity.TileTypeRegistry;
import entity.WaterTileType;
import interface_adapter.map.MapState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Configures terrain types and their classpath images for the bundled maps. */
final class MapTiles {
    private static final int FIRST_WALKABLE = 100;
    private static final int LAST_WALKABLE = 244;
    private static final int FIRST_BLOCKED = 500;
    private static final int LAST_BLOCKED = 832;
    /**
     * Dungeon furniture and clutter drawn with IDs from the blocked range: barrels, crates,
     * vases, gold piles and the floor pieces around them. The player, mobs and spells all treat
     * them as floor, so only walls, the void around the dungeon and water block movement.
     */
    static final Set<Integer> WALKABLE_CLUTTER = Set.of(
            552, 553, 554, 558, 559, 560, 562, 563, 564, 565, 566, 569, 571, 572, 578, 579,
            580, 581, 582, 583, 585, 589, 590, 591, 592, 593, 599, 600, 604, 605, 606, 607,
            618, 622, 623, 625, 626, 637, 638, 639, 640, 641, 650, 651, 657, 658, 659, 660,
            661, 663, 664, 665, 666, 667, 674, 675, 676, 682, 683, 687, 688, 690, 691, 692,
            715, 717, 719, 720, 723, 724, 749, 752, 754, 755, 756);
    private static final TileType WATER = new WaterTileType();
    private static final TileType DIRT = new DirtTileType();
    private static final Map<Integer, String> ARENA_IMAGES = Map.of(
            WATER.getId(), "/tiles/water.png", DIRT.getId(), "/tiles/dirt.png");

    private MapTiles() {
    }

    static TileTypeRegistry registry() {
        List<TileType> types = new ArrayList<>(List.of(WATER, DIRT));
        for (int id = FIRST_WALKABLE; id <= LAST_WALKABLE; id++) {
            types.add(new BasicTileType(id, true));
        }
        for (int id = FIRST_BLOCKED; id <= LAST_BLOCKED; id++) {
            types.add(new BasicTileType(id, WALKABLE_CLUTTER.contains(id)));
        }
        return new TileTypeRegistry(types);
    }

    /**
     * Selects an image once for each terrain ID present in the loaded map.
     *
     * @param state the loaded map whose terrain IDs need images
     * @return the absolute classpath image path for each terrain ID in the map
     */
    static Map<Integer, String> imagesFor(MapState state) {
        Map<Integer, String> paths = new HashMap<>();
        for (int row = 0; row < state.getRowCount(); row++) {
            for (int col = 0; col < state.getColumnCount(); col++) {
                int id = state.getTileId(col, row);
                paths.computeIfAbsent(id, key -> ARENA_IMAGES.getOrDefault(
                        key, "/tiles/dungeon/" + key + ".png"));
            }
        }
        return paths;
    }
}
