package app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.CachingMapDataAccessObject;
import data_access.FileMapDataAccessObject;
import entity.TileMap;
import entity.TileTypeRegistry;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.MapLayer;

/** Checks dungeon terrain and artwork through the same map configuration as game startup. */
class DungeonMapTest {
    private static final int TILE_SIZE = 32;
    private static final String DUNGEON = "dungeon1.txt";

    @Test
    void registersBothWalkingRulesAndRejectsUnusedIds() {
        TileTypeRegistry types = MapBuilder.standardTileTypes();
        for (int id = 100; id <= 233; id++) {
            assertTrue(types.fromId(id).isWalkable(), "Expected walkable tile " + id);
        }
        for (int id = 500; id <= 756; id++) {
            assertFalse(types.fromId(id).isWalkable(), "Expected blocked tile " + id);
        }
        for (int id : List.of(99, 234, 499, 757)) {
            assertThrows(IllegalArgumentException.class, () -> types.fromId(id));
        }
    }

    @Test
    void loadsAndDrawsTheBundledDungeonAtItsNativeSize() throws Exception {
        CachingMapDataAccessObject maps = new CachingMapDataAccessObject(
                new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
        TileMap map = maps.load(DUNGEON);
        assertEquals(3072, map.getWidthInPixels());
        assertEquals(2048, map.getHeightInPixels());

        BufferedImage canvas = new BufferedImage(map.getWidthInPixels(), map.getHeightInPixels(),
                BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            MapLayer layer = new MapBuilder().build(maps, DUNGEON, TILE_SIZE,
                    message -> fail(message));
            assertNotNull(layer);
            Graphics2D graphics = canvas.createGraphics();
            try {
                layer.draw(graphics);
            } finally {
                graphics.dispose();
            }
        });
        assertTileArtwork(map, canvas, map.getColumnCount() / 2, map.getRowCount() / 2);
        assertTileArtwork(map, canvas, map.getColumnCount() - 1, map.getRowCount() - 1);
    }

    private void assertTileArtwork(TileMap map, BufferedImage canvas, int col, int row)
            throws IOException {
        int id = map.getTile(col, row).getId();
        BufferedImage tile = ImageIO.read(getClass().getResource("/tiles/dungeon/" + id + ".png"));
        int[] expected = tile.getRGB(0, 0, TILE_SIZE, TILE_SIZE, null, 0, TILE_SIZE);
        int[] drawn = canvas.getRGB(col * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE,
                null, 0, TILE_SIZE);
        assertArrayEquals(expected, drawn, "Incorrect artwork for tile " + id);
    }
}
