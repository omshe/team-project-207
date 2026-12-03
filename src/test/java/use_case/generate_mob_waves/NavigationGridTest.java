package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Hitbox;
import org.junit.jupiter.api.Test;

/** Checks the distance map that routes mobs around walls. */
class NavigationGridTest {
    private static final int CELL = 32;

    /**
     * Builds a grid for 32 x 32 mobs (exactly one cell) on a map drawn as text: '#' is a wall,
     * anything else is floor.
     */
    private static NavigationGrid gridFor(String... rows) {
        StandableArea terrain = area -> {
            int firstColumn = (int) Math.floor(area.getX() / CELL);
            int lastColumn = (int) Math.ceil(area.getRight() / CELL) - 1;
            int firstRow = (int) Math.floor(area.getY() / CELL);
            int lastRow = (int) Math.ceil(area.getBottom() / CELL) - 1;
            for (int row = firstRow; row <= lastRow; row++) {
                for (int column = firstColumn; column <= lastColumn; column++) {
                    if (row < 0 || row >= rows.length || column < 0
                            || column >= rows[row].length() || rows[row].charAt(column) == '#') {
                        return false;
                    }
                }
            }
            return true;
        };
        return new NavigationGrid(CELL, CELL, CELL, rows[0].length(), rows.length, terrain);
    }

    private static Hitbox mobAt(int column, int row) {
        return new Hitbox(column * CELL, row * CELL, CELL, CELL);
    }

    @Test
    void distancesGoRoundWall() {
        NavigationGrid grid = gridFor(
                ".....",
                ".###.",
                ".....");
        // A target in the middle of the bottom row.
        grid.aimAt(mobAt(2, 2));
        assertEquals(0, grid.distanceAt(2, 2));
        assertEquals(NavigationGrid.UNREACHED, grid.distanceAt(2, 1));
        // Straight above the target the way is blocked, so it is 2 + 2 + 2 steps round.
        assertEquals(grid.distanceAt(0, 0), grid.distanceAt(4, 0));
        assertTrue(grid.distanceAt(2, 0) > grid.distanceAt(0, 0));
    }

    @Test
    void cellBehindThinWallIsNotNextToTheTarget() {
        NavigationGrid grid = gridFor(
                "......",
                "......",
                "#####.",
                "......");
        // The target is just below the wall; the cell just above it is only one tile away, but
        // the way round goes through the gap at the end.
        grid.aimAt(mobAt(2, 3));
        assertTrue(grid.distanceAt(2, 1) > 0);
        assertNotNull(grid.nextCell(mobAt(2, 1)));
    }

    @Test
    void sealedOffCellsAreUnreached() {
        NavigationGrid grid = gridFor(
                "..#..",
                "..#..",
                "..#..");
        grid.aimAt(mobAt(0, 1));
        assertEquals(NavigationGrid.UNREACHED, grid.distanceAt(4, 1));
        assertNull(grid.nextCell(mobAt(4, 1)));
    }

    @Test
    void outsideTheGridIsUnreached() {
        NavigationGrid grid = gridFor("...");
        grid.aimAt(mobAt(0, 0));
        assertEquals(NavigationGrid.UNREACHED, grid.distanceAt(-1, 0));
        assertEquals(NavigationGrid.UNREACHED, grid.distanceAt(0, 5));
    }

    @Test
    void followingNextCellLeadsRoundTheWallToTheTarget() {
        NavigationGrid grid = gridFor(
                "......",
                "#####.",
                "......");
        grid.aimAt(mobAt(0, 2));
        int[] cell = {0, 0};
        int steps = 0;
        while (grid.distanceAt(cell[0], cell[1]) > 0 && steps < 50) {
            int[] next = grid.nextCell(mobAt(cell[0], cell[1]));
            assertNotNull(next);
            assertTrue(grid.distanceAt(next[0], next[1]) < grid.distanceAt(cell[0], cell[1]));
            cell = next;
            steps = steps + 1;
        }
        assertEquals(0, grid.distanceAt(cell[0], cell[1]));
    }

    @Test
    void mobBetweenCellsFirstLinesUpWithTheBestOne() {
        NavigationGrid grid = gridFor(
                ".....",
                ".....");
        grid.aimAt(mobAt(4, 0));
        // Between cells (1, 0) and (2, 0): the one nearer the target comes first.
        assertArrayEquals(new int[] {2, 0}, grid.nextCell(new Hitbox(40, 0, CELL, CELL)));
    }

    @Test
    void stepsDiagonallyOnlyPastTwoOpenCells() {
        NavigationGrid open = gridFor(
                "...",
                "...",
                "...");
        open.aimAt(mobAt(2, 2));
        int[] next = open.nextCell(mobAt(0, 0));
        assertNotNull(next);
        assertArrayEquals(new int[] {1, 1}, next);

        NavigationGrid corner = gridFor(
                "...",
                ".#.",
                "...");
        corner.aimAt(mobAt(2, 2));
        int[] around = corner.nextCell(mobAt(0, 0));
        assertNotNull(around);
        // It may not cut past the wall's corner, so it moves straight.
        assertTrue(around[0] == 0 || around[1] == 0);
    }

    @Test
    void arrivedMobsAndUnreachedCellsHaveNoCellAfter() {
        NavigationGrid grid = gridFor(
                "....#.",
                "....#.");
        grid.aimAt(mobAt(0, 0));
        assertNull(grid.nextCell(mobAt(0, 0)));
        assertNull(grid.cellAfter(new int[] {0, 0}));
        assertNull(grid.cellAfter(new int[] {5, 0}));
        assertArrayEquals(new int[] {2, 0}, grid.cellAfter(new int[] {3, 0}));
    }

    @Test
    void cellWhoseWayToTheTargetClipsWallCornerIsNoGoal() {
        NavigationGrid grid = gridFor(
                ".#.",
                "..#",
                "...");
        // A small target near the corner shared by the two walls. The top-right cell is
        // within half a cell of it, but walking straight at it clips the wall above the target.
        grid.aimAt(new Hitbox(40, 40, 16, 16));
        assertEquals(NavigationGrid.UNREACHED, grid.distanceAt(2, 0));
        assertEquals(0, grid.distanceAt(1, 1));
    }

    @Test
    void movingWithinOneCellUpdatesTheGoalCells() {
        NavigationGrid grid = gridFor(".......");
        grid.aimAt(mobAt(0, 0));
        assertEquals(1, grid.distanceAt(2, 0));
        // Still in cell 0, but now only 12 px from cell 2, so cell 2 becomes a goal.
        grid.aimAt(new Hitbox(20, 0, CELL, CELL));
        assertEquals(0, grid.distanceAt(2, 0));
    }

    @Test
    void reAimingKeepsTheDistancesWhileTheGoalCellsStayTheSame() {
        NavigationGrid grid = gridFor(".......");
        grid.aimAt(mobAt(0, 0));
        int before = grid.distanceAt(6, 0);
        grid.aimAt(new Hitbox(10, 0, CELL, CELL));
        assertEquals(before, grid.distanceAt(6, 0));
        grid.aimAt(mobAt(6, 0));
        assertEquals(0, grid.distanceAt(6, 0));
    }
}
