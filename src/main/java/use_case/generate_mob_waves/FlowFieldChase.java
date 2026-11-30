package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import entity.MovementSpace;
import java.util.HashMap;
import java.util.Map;

/**
 * Finds the way to the player through the map's walkable ground, so mobs walk around walls and
 * water instead of getting stuck behind them.
 *
 * <ul>
 *   <li><b>Open line:</b> if the mob could walk in a straight line until it touches the
 *       target, it does exactly what {@link DirectChase} does, so chasing in the open stays
 *       smooth.</li>
 *   <li><b>Something in the way:</b> it follows a {@link NavigationGrid} for its size: one
 *       cell at a time, always to a cell fewer steps from the target, so it takes a shortest
 *       route on the grid. If another mob blocks the next cell, it aims one cell further
 *       along the route so it can step round instead of waiting. If it still cannot move
 *       (for example, when a whole step would end inside the target), it falls back to
 *       heading straight at the target for that tick, which stops at first contact.</li>
 *   <li><b>No route:</b> if no route leads to the target (for example, the target stands
 *       where no mob of that size fits), it falls back to heading straight at it.</li>
 * </ul>
 *
 * <p>One grid is kept per mob size and reused for every mob of that size, so the work per
 * tick stays small however many mobs there are. Because grids are kept, one instance must
 * only ever be used with one map.
 */
public final class FlowFieldChase implements ChaseStrategy {
    /** Straight-line checks look at the mob's box this many times per cell travelled. */
    private static final int CHECKS_PER_CELL = 4;

    private final double cellSize;
    private final int columns;
    private final int rows;
    private final Map<String, NavigationGrid> gridsBySize = new HashMap<>();

    /**
     * Creates a route-finder for one map.
     *
     * @param cellSize    the grid cell side, in pixels; normally one map tile
     * @param worldWidth  the world's width, in pixels
     * @param worldHeight the world's height, in pixels
     * @throws IllegalArgumentException if a value is not positive and finite
     */
    public FlowFieldChase(double cellSize, double worldWidth, double worldHeight) {
        if (!(cellSize > 0 && worldWidth > 0 && worldHeight > 0)
                || Double.isInfinite(cellSize + worldWidth + worldHeight)) {
            throw new IllegalArgumentException("Cell and world sizes must be positive");
        }
        this.cellSize = cellSize;
        this.columns = (int) Math.ceil(worldWidth / cellSize);
        this.rows = (int) Math.ceil(worldHeight / cellSize);
    }

    @Override
    public void chase(Enemy chaser, Hitbox target, MovementSpace space, StandableArea terrain) {
        Hitbox body = chaser.getHitbox();
        if (hasOpenLine(body, target, terrain)) {
            chaser.pursue(target, space);
            return;
        }
        NavigationGrid grid = gridFor(body, terrain);
        grid.aimAt(target);
        int[] cell = grid.nextCell(body);
        if (cell == null) {
            chaser.pursue(target, space);
            return;
        }
        // Route steps may pass close to the target but must never end inside it.
        MovementSpace clearOfTarget = (current, next) -> !next.overlaps(target)
                && space.canOccupy(current, next);
        chaser.moveToward(cell[0] * cellSize, cell[1] * cellSize, clearOfTarget);
        if (chaser.isMoving()) {
            return;
        }
        // Blocked, usually by another mob: aim one cell further along the route, which often
        // lets it step around the mob in the way instead of waiting behind it for ever. Only
        // if it can get there in a straight line, so it never cuts past a wall's corner.
        int[] cellAfter = grid.cellAfter(cell);
        if (cellAfter != null && grid.canSlideTo(body, cellAfter[0], cellAfter[1])) {
            chaser.moveToward(cellAfter[0] * cellSize, cellAfter[1] * cellSize, clearOfTarget);
            if (chaser.isMoving()) {
                return;
            }
        }
        // Still stuck. A route step that would end inside the target is refused whole, so
        // close the last gap the way direct chasing does: it stops at first contact.
        chaser.pursue(target, space);
    }

    /**
     * Returns whether the mob could slide its box straight toward the target's centre, on
     * standable ground the whole way, until it touches the target. Positions are checked
     * often enough that no wall tile can be skipped between two of them.
     */
    private boolean hasOpenLine(Hitbox body, Hitbox target, StandableArea terrain) {
        double deltaX = target.getCenterX() - body.getCenterX();
        double deltaY = target.getCenterY() - body.getCenterY();
        double contact = Math.min(1, body.firstContactAlong(deltaX, deltaY, target));
        double length = Math.hypot(deltaX, deltaY) * contact;
        int checks = (int) Math.ceil(length * CHECKS_PER_CELL / cellSize);
        for (int check = 1; check <= checks; check++) {
            double fraction = contact * check / checks;
            Hitbox along = new Hitbox(body.getX() + deltaX * fraction,
                    body.getY() + deltaY * fraction, body.getWidth(), body.getHeight());
            if (!terrain.isStandable(along)) {
                return false;
            }
        }
        return true;
    }

    private NavigationGrid gridFor(Hitbox body, StandableArea terrain) {
        String size = body.getWidth() + "x" + body.getHeight();
        NavigationGrid grid = gridsBySize.get(size);
        if (grid == null) {
            grid = new NavigationGrid(body.getWidth(), body.getHeight(), cellSize, columns, rows,
                    terrain);
            gridsBySize.put(size, grid);
        }
        return grid;
    }
}
