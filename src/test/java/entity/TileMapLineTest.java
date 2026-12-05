package entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks whether straight lines between two points cross only walkable tiles. */
class TileMapLineTest {
    private static final int TILE = 32;
    private static final TileType FLOOR = new BasicTileType(0, true);
    private static final TileType WALL = new BasicTileType(1, false);

    /** Builds a map from rows of text: '.' is floor, '#' is a wall. */
    private static TileMap map(String... rows) {
        TileType[][] tiles = new TileType[rows.length][rows[0].length()];
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) == '#') {
                    tiles[row][column] = WALL;
                } else {
                    tiles[row][column] = FLOOR;
                }
            }
        }
        return new TileMap(tiles, TILE);
    }

    /** Returns the pixel centre of a tile index. */
    private static double centre(int index) {
        return index * TILE + TILE / 2.0;
    }

    @Test
    void lineOverOpenFloorIsWalkableEitherWay() {
        TileMap open = map(
                "....",
                "....",
                "....");
        assertTrue(open.isLineWalkable(centre(0), centre(0), centre(3), centre(2)));
        assertTrue(open.isLineWalkable(centre(3), centre(2), centre(0), centre(0)));
        assertTrue(open.isLineWalkable(centre(1), centre(1), centre(1), centre(1)));
    }

    @Test
    void wallAnywhereOnTheLineBlocksIt() {
        TileMap walled = map(
                "..#..",
                ".....");
        assertFalse(walled.isLineWalkable(centre(0), centre(0), centre(4), centre(0)));
        assertFalse(walled.isLineWalkable(centre(4), centre(0), centre(0), centre(0)));
        // The row below runs past the wall without touching it.
        assertTrue(walled.isLineWalkable(centre(0), centre(1), centre(4), centre(1)));
    }

    @Test
    void steepAndShallowLinesCheckEveryTileTheyCross() {
        TileMap walled = map(
                "...",
                "..#",
                "...");
        // From the top-left tile to the bottom-right tile, the line clips the wall's corner area.
        assertFalse(walled.isLineWalkable(centre(0), 4, centre(2), centre(2)));
        // A line that stays left of the wall is clear.
        assertTrue(walled.isLineWalkable(centre(0), centre(0), centre(1), centre(2)));
    }

    @Test
    void lineCannotSlipDiagonallyBetweenTwoTouchingWalls() {
        TileMap corner = map(
                ".#",
                "#.");
        assertFalse(corner.isLineWalkable(centre(0), centre(0), centre(1), centre(1)));
        assertFalse(corner.isLineWalkable(centre(1), centre(1), centre(0), centre(0)));
    }

    @Test
    void lineThroughWallCornerAtAnUnevenSlopeIsBlockedBothWays() {
        // Only the tile at column 2, row 4 is a wall; the line touches its corner at (64, 160).
        TileMap cornerOnly = map(
                ".....",
                ".....",
                ".....",
                ".....",
                "..#..",
                ".....",
                ".....",
                ".....",
                ".....");
        assertFalse(cornerOnly.isLineWalkable(48, 48, 80, 272));
        assertFalse(cornerOnly.isLineWalkable(80, 272, 48, 48));
    }

    @Test
    void endpointOnWallOrOutsideTheMapIsNotWalkable() {
        TileMap walled = map(
                ".#",
                "..");
        assertFalse(walled.isLineWalkable(centre(0), centre(0), centre(1), centre(0)));
        assertFalse(walled.isLineWalkable(centre(0), centre(0), -1, centre(0)));
        assertFalse(walled.isLineWalkable(centre(0), centre(0), Double.NaN, centre(0)));
    }
}
