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
import entity.Player;
import entity.TileMap;
import entity.TileType;
import entity.TileTypeRegistry;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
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
        for (int id = 100; id <= 244; id++) {
            assertTrue(types.fromId(id).isWalkable(), "Expected walkable tile " + id);
        }
        for (int id = 500; id <= 832; id++) {
            assertEquals(MapTiles.WALKABLE_CLUTTER.contains(id), types.fromId(id).isWalkable(),
                    "Only furniture and clutter in the blocked range is walkable, not " + id);
        }
        for (int id : List.of(99, 245, 499, 833)) {
            assertThrows(IllegalArgumentException.class, () -> types.fromId(id));
        }
    }

    @Test
    void onlyWallsTheVoidAndWaterBlockWalking() {
        TileTypeRegistry types = MapBuilder.standardTileTypes();
        // A barrel, a crate, a vase, a gold pile and the floor beside a table.
        for (int id : List.of(641, 580, 562, 569, 592)) {
            assertTrue(types.fromId(id).isWalkable(), "Expected walkable clutter " + id);
        }
        // The void, brick wall, a wall torch, a wall shield, a pillar, an arch and water.
        for (int id : List.of(500, 515, 514, 516, 818, 831, 668, 781)) {
            assertFalse(types.fromId(id).isWalkable(), "Expected blocked tile " + id);
        }
    }

    @Test
    void blocksBothTilesAcrossEachFormerGate() throws Exception {
        TileMap map = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load(DUNGEON);
        List<Point> gateFeet = List.of(new Point(15, 3), new Point(9, 6), new Point(78, 6),
                new Point(35, 25), new Point(75, 25), new Point(7, 46));
        for (Point left : gateFeet) {
            assertFalse(dungeonTile(map, left.x, left.y).isWalkable(), "Left side at " + left);
            assertFalse(dungeonTile(map, left.x + 1, left.y).isWalkable(), "Right side at " + left);
        }
    }

    @Test
    void partitionsBlockTwoColumnsWithWalkableGroundOnEachSide() throws Exception {
        TileMap map = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load(DUNGEON);
        List<Point> leftEdges = List.of(new Point(24, 12), new Point(67, 15), new Point(68, 33),
                new Point(74, 33), new Point(85, 33), new Point(16, 48), new Point(14, 52),
                new Point(47, 53), new Point(34, 55), new Point(86, 55), new Point(20, 58));
        for (Point left : leftEdges) {
            assertTrue(dungeonTile(map, left.x - 1, left.y).isWalkable(),
                    "West approach at " + left);
            assertFalse(dungeonTile(map, left.x, left.y).isWalkable(), "West wall tile at " + left);
            assertFalse(dungeonTile(map, left.x + 1, left.y).isWalkable(),
                    "East wall tile at " + left);
            assertTrue(dungeonTile(map, left.x + 2, left.y).isWalkable(),
                    "East approach at " + left);
        }
    }

    @Test
    void keepsPassageCornersOpenBesideTheSteppedWalls() throws Exception {
        TileMap map = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load(DUNGEON);
        for (Point corner : List.of(new Point(24, 27), new Point(64, 50), new Point(62, 51))) {
            assertTrue(dungeonTile(map, corner.x, corner.y).isWalkable(),
                    "Passage corner " + corner);
        }
    }

    @Test
    void keepsWaterBlockedAndEveryAdjacentBankTileWalkable() throws Exception {
        TileMap map = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load(DUNGEON);
        assertPoolAndBank(map, new Rectangle(45, 8, 6, 2), new Rectangle(41, 10, 14, 4),
                new Rectangle(45, 14, 6, 3));
        assertPoolAndBank(map, new Rectangle(6, 33, 7, 5));
        assertPoolAndBank(map, new Rectangle(67, 53, 3, 1), new Rectangle(65, 54, 7, 3),
                new Rectangle(67, 57, 3, 1));
    }

    private void assertPoolAndBank(TileMap map, Rectangle... waterSections) {
        for (Rectangle section : waterSections) {
            for (int row = section.y - 1; row <= section.y + section.height; row++) {
                for (int col = section.x - 1; col <= section.x + section.width; col++) {
                    Point tile = new Point(col, row);
                    boolean onBank = Arrays.stream(waterSections)
                            .noneMatch(water -> water.contains(tile));
                    assertEquals(onBank, dungeonTile(map, col, row).isWalkable(),
                            "Unexpected pool collision at (" + col + ", " + row + ")");
                }
            }
        }
    }

    @Test
    void loadsAndDrawsTheBundledDungeonAtItsNativeSize() throws Exception {
        CachingMapDataAccessObject maps = new CachingMapDataAccessObject(
                new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
        TileMap map = maps.load(DUNGEON);
        assertEquals(4032, map.getWidthInPixels());
        assertEquals(2688, map.getHeightInPixels());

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

    @Test
    void startsAtTheRecommendedDungeonTileWithTheWholePlayerOnFloor() throws Exception {
        TileMap map = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load(DUNGEON);
        Player player = Main.createSession(DUNGEON, map).getPlayer();
        assertEquals(1888, player.getX());
        assertEquals(1472, player.getY());
        assertEquals(48, player.getSize());
        for (int row = 46; row <= 47; row++) {
            for (int col = 59; col <= 60; col++) {
                assertTrue(map.getTile(col, row).isWalkable());
            }
        }
    }

    @Test
    void rejectsSpawnThatOverlapsOneBlockedTileOrTheMapEdge() {
        TileTypeRegistry types = MapBuilder.standardTileTypes();
        TileType[][] tiles = new TileType[48][61];
        for (TileType[] row : tiles) {
            Arrays.fill(row, types.fromId(100));
        }
        tiles[47][60] = types.fromId(500);
        TileMap blocked = new TileMap(tiles, TILE_SIZE);
        TileMap tooShort = new TileMap(Arrays.copyOf(tiles, 47), TILE_SIZE);

        for (TileMap invalid : List.of(blocked, tooShort)) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> Main.createSession(DUNGEON, invalid));
            assertTrue(error.getMessage().contains("starting position"));
        }
    }

    @Test
    void originalArenaStillStartsWithThePlayerAtItsCentre() throws Exception {
        TileMap arena = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("level1.txt");
        Player player = Main.createSession("level1.txt", arena).getPlayer();
        assertEquals(456, player.getX());
        assertEquals(296, player.getY());
    }

    private TileType dungeonTile(TileMap map, int column, int row) {
        return map.getTile(column + 15, row + 10);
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
