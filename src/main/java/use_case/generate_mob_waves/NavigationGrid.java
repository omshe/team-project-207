package use_case.generate_mob_waves;

import entity.Hitbox;
import java.util.Arrays;

/**
 * A map of how many grid steps a mob of one size needs to reach the target, used to route it
 * around walls and water.
 *
 * <p>The world is split into square cells. A cell is <em>open</em> when a mob whose top-left
 * corner sits on the cell's top-left corner would stand entirely on walkable ground. Which
 * cells are open is worked out once, because the map never changes. Distances are found by a
 * breadth-first search that spreads out through open cells, one step per neighbouring cell
 * (up, down, left or right), so one search serves every mob of this size.
 *
 * <p>The search starts from the <em>goal cells</em>: open cells within half a cell of the
 * target from which a mob could walk straight into contact with it. The search is redone only
 * when the target moves and that changes which cells are goal cells.
 *
 * <p>A mob follows the map by always heading for a neighbouring cell with a smaller distance.
 * It may also step diagonally, but only past two open cells, so it never clips a corner.
 */
final class NavigationGrid {
    /** Distance of a cell the search has not reached (closed, or cut off from the target). */
    static final int UNREACHED = -1;
    /** How close, in pixels, a mob must be to a cell's corner to count as standing on it. */
    private static final double ON_CELL_TOLERANCE = 1e-6;
    /** Straight neighbours first, so ties between equally good cells prefer straight moves. */
    private static final int[][] NEIGHBOURS = {
        {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1},
    };
    private static final int[][] STRAIGHT_NEIGHBOURS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** A straight slide to a nearby cell is checked at this many points per cell travelled. */
    private static final int SLIDE_CHECKS_PER_CELL = 4;

    private final double cellSize;
    private final int columns;
    private final int rows;
    private final double mobWidth;
    private final double mobHeight;
    private final StandableArea terrain;
    private final boolean[] open;
    private final int[] distance;
    /** The target last aimed at, or {@code null} before the first aim. */
    private Hitbox lastTarget;
    /** The goal cells (as cell indices) the current distances lead to. */
    private int[] goalCells;

    /**
     * Creates the grid for mobs of one size and works out which cells are open.
     *
     * @param mobWidth  the mobs' hitbox width, in pixels
     * @param mobHeight the mobs' hitbox height, in pixels
     * @param cellSize  the cell side, in pixels; normally one map tile; must be positive
     * @param columns   how many cells across; must be positive
     * @param rows      how many cells down; must be positive
     * @param terrain   where mobs could stand on the map alone
     */
    NavigationGrid(double mobWidth, double mobHeight, double cellSize, int columns, int rows,
                   StandableArea terrain) {
        this.cellSize = cellSize;
        this.columns = columns;
        this.rows = rows;
        this.mobWidth = mobWidth;
        this.mobHeight = mobHeight;
        this.terrain = terrain;
        this.open = new boolean[columns * rows];
        this.distance = new int[columns * rows];
        Arrays.fill(distance, UNREACHED);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                open[indexOf(column, row)] = terrain.isStandable(boxAt(column, row));
            }
        }
    }

    /**
     * Makes the distances lead to the target. The goal cells are worked out again whenever the
     * target has moved at all, because even a move within one cell can change them; the
     * search is redone only when they did change.
     *
     * @param target the hitbox to reach
     */
    void aimAt(Hitbox target) {
        if (lastTarget != null && sameBox(lastTarget, target)) {
            return;
        }
        lastTarget = target;
        int[] goals = goalCellsFor(target);
        if (Arrays.equals(goals, goalCells)) {
            return;
        }
        goalCells = goals;
        spreadFrom(goals);
    }

    /**
     * Returns how many steps a mob standing on the cell needs to reach the target.
     *
     * @param column the cell's column
     * @param row    the cell's row
     * @return 0 on a goal cell (within half a cell of the target, with a straight way into
     *     contact), or {@link #UNREACHED} if the cell is closed, outside the grid, or has no
     *     open route to the target
     */
    int distanceAt(int column, int row) {
        if (!isInside(column, row)) {
            return UNREACHED;
        }
        return distance[indexOf(column, row)];
    }

    /**
     * Returns the cell a mob should head for next.
     *
     * <p>Of the (up to four) cells around the mob's top-left corner, it picks the one nearest
     * the target that the mob can slide to in a straight line (so it never cuts past a wall's
     * corner); if it can slide to none of them, it picks the nearest the target anyway. While
     * the mob is not yet on that cell, that cell is the answer; once it is, the answer is the
     * neighbouring cell with the smallest distance.
     *
     * @param body the mob's hitbox
     * @return {@code {column, row}} of the next cell, or {@code null} if the mob has arrived
     *     next to the target or no route leads there from where it stands
     */
    int[] nextCell(Hitbox body) {
        int[] nearest = nearestReachedCell(body);
        if (nearest == null) {
            return null;
        }
        double offsetX = body.getX() - nearest[0] * cellSize;
        double offsetY = body.getY() - nearest[1] * cellSize;
        if (Math.hypot(offsetX, offsetY) > ON_CELL_TOLERANCE) {
            return nearest;
        }
        if (distanceAt(nearest[0], nearest[1]) == 0) {
            return null;
        }
        return steepestNeighbour(nearest[0], nearest[1]);
    }

    /**
     * Returns the cell after the given one on the way to the target, for a mob whose way to
     * the given cell is blocked (usually by another mob) and needs another way forward.
     *
     * @param cell {@code {column, row}} of a cell
     * @return {@code {column, row}} of its neighbour with the smallest distance, or
     *     {@code null} if the cell is unreached or already next to the target
     */
    int[] cellAfter(int[] cell) {
        int cellDistance = distanceAt(cell[0], cell[1]);
        if (cellDistance == UNREACHED || cellDistance == 0) {
            return null;
        }
        return steepestNeighbour(cell[0], cell[1]);
    }

    /**
     * Returns the indices, in ascending order, of the open cells where a mob would be within
     * half a cell of the target and could walk straight into contact with it.
     */
    private int[] goalCellsFor(Hitbox target) {
        // Keeping the reach under a whole cell means a cell on the far side of a one-tile wall
        // never qualifies. Being close is not enough, though: a wall corner can still stand
        // between the cell and the target, so the straight walk into contact must be clear too.
        // Only cells near the target can qualify, so only those are checked.
        double goalReach = cellSize / 2;
        int firstColumn = Math.max(0, cellIndex(target.getX() - mobWidth - cellSize));
        int lastColumn = Math.min(columns - 1, cellIndex(target.getRight() + cellSize));
        int firstRow = Math.max(0, cellIndex(target.getY() - mobHeight - cellSize));
        int lastRow = Math.min(rows - 1, cellIndex(target.getBottom() + cellSize));
        int checkedColumns = Math.max(0, lastColumn - firstColumn + 1);
        int checkedRows = Math.max(0, lastRow - firstRow + 1);
        int[] found = new int[checkedColumns * checkedRows];
        int count = 0;
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                int index = indexOf(column, row);
                Hitbox box = boxAt(column, row);
                if (open[index] && box.separationFrom(target) <= goalReach
                        && StraightApproach.isClear(box, target, terrain, cellSize)) {
                    found[count] = index;
                    count = count + 1;
                }
            }
        }
        return Arrays.copyOf(found, count);
    }

    /** Breadth-first search outward from the goal cells. */
    private void spreadFrom(int[] goals) {
        Arrays.fill(distance, UNREACHED);
        int[] queue = new int[columns * rows];
        int head = 0;
        int tail = 0;
        for (int goal : goals) {
            distance[goal] = 0;
            queue[tail] = goal;
            tail = tail + 1;
        }

        while (head < tail) {
            int index = queue[head];
            head = head + 1;
            int column = index % columns;
            int row = index / columns;
            for (int[] step : STRAIGHT_NEIGHBOURS) {
                int nextColumn = column + step[0];
                int nextRow = row + step[1];
                if (!isInside(nextColumn, nextRow)) {
                    continue;
                }
                int next = indexOf(nextColumn, nextRow);
                if (open[next] && distance[next] == UNREACHED) {
                    distance[next] = distance[index] + 1;
                    queue[tail] = next;
                    tail = tail + 1;
                }
            }
        }
    }

    /**
     * Returns whether a mob could slide its box in a straight line from where it is to the
     * cell's corner, on standable ground the whole way. Used for cells at most a couple of
     * cells away.
     *
     * @param body   the mob's hitbox
     * @param column the cell's column
     * @param row    the cell's row
     * @return {@code true} if every point checked along the way is standable
     */
    boolean canSlideTo(Hitbox body, int column, int row) {
        double deltaX = column * cellSize - body.getX();
        double deltaY = row * cellSize - body.getY();
        double length = Math.hypot(deltaX, deltaY);
        int checks = Math.max(1, (int) Math.ceil(length * SLIDE_CHECKS_PER_CELL / cellSize));
        for (int check = 1; check <= checks; check++) {
            double fraction = (double) check / checks;
            Hitbox along = new Hitbox(body.getX() + deltaX * fraction,
                    body.getY() + deltaY * fraction, body.getWidth(), body.getHeight());
            if (!terrain.isStandable(along)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The reached cell around the mob's corner nearest the target, preferring cells it can
     * slide to; ties go to the closer cell.
     */
    private int[] nearestReachedCell(Hitbox body) {
        int[] best = nearestReachedCell(body, true);
        if (best == null) {
            best = nearestReachedCell(body, false);
        }
        return best;
    }

    private int[] nearestReachedCell(Hitbox body, boolean slideOnly) {
        int baseColumn = cellIndex(body.getX());
        int baseRow = cellIndex(body.getY());
        int[] best = null;
        int bestDistance = 0;
        double bestGap = 0;
        for (int row = baseRow; row <= baseRow + 1; row++) {
            for (int column = baseColumn; column <= baseColumn + 1; column++) {
                int cellDistance = distanceAt(column, row);
                if (cellDistance == UNREACHED) {
                    continue;
                }
                if (slideOnly && !canSlideTo(body, column, row)) {
                    continue;
                }
                double gap = Math.hypot(body.getX() - column * cellSize,
                        body.getY() - row * cellSize);
                if (best == null || cellDistance < bestDistance
                        || cellDistance == bestDistance && gap < bestGap) {
                    best = new int[] {column, row};
                    bestDistance = cellDistance;
                    bestGap = gap;
                }
            }
        }
        return best;
    }

    /** The neighbour with the smallest distance, below this cell's; diagonals need room. */
    private int[] steepestNeighbour(int column, int row) {
        int[] best = null;
        int bestDistance = distanceAt(column, row);
        for (int[] step : NEIGHBOURS) {
            int nextColumn = column + step[0];
            int nextRow = row + step[1];
            int nextDistance = distanceAt(nextColumn, nextRow);
            if (nextDistance == UNREACHED || nextDistance >= bestDistance) {
                continue;
            }
            boolean diagonal = step[0] != 0 && step[1] != 0;
            if (diagonal && !(isOpen(nextColumn, row) && isOpen(column, nextRow))) {
                continue;
            }
            best = new int[] {nextColumn, nextRow};
            bestDistance = nextDistance;
        }
        return best;
    }

    private static boolean sameBox(Hitbox first, Hitbox second) {
        return first.getX() == second.getX() && first.getY() == second.getY()
                && first.getWidth() == second.getWidth()
                && first.getHeight() == second.getHeight();
    }

    private boolean isOpen(int column, int row) {
        return isInside(column, row) && open[indexOf(column, row)];
    }

    private boolean isInside(int column, int row) {
        return column >= 0 && column < columns && row >= 0 && row < rows;
    }

    private int indexOf(int column, int row) {
        return row * columns + column;
    }

    private int cellIndex(double pixel) {
        return (int) Math.floor(pixel / cellSize);
    }

    private Hitbox boxAt(int column, int row) {
        return new Hitbox(column * cellSize, row * cellSize, mobWidth, mobHeight);
    }
}
