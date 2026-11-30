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

/** Configures terrain types and their classpath images for the bundled maps. */
final class MapTiles {
    private static final int FIRST_WALKABLE = 100;
    private static final int LAST_WALKABLE = 233;
    private static final int FIRST_BLOCKED = 500;
    private static final int LAST_BLOCKED = 756;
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
            types.add(new BasicTileType(id, false));
        }
        return new TileTypeRegistry(types);
    }

    /** Selects an image once for each terrain ID present in the loaded map. */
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
