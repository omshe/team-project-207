package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.Hitbox;
import entity.MovementSpace;
import org.junit.jupiter.api.Test;

/** Checks that mobs following routes find their way round walls to the player. */
class FlowFieldChaseTest {
    private static final int CELL = 32;
    private static final double TOLERANCE = 1e-9;

    /** Map-only standing rule for a map drawn as text: '#' is a wall, anything else floor. */
    private static StandableArea terrainOf(String... rows) {
        return area -> {
            if (!area.isInsideWorld(rows[0].length() * CELL, rows.length * CELL)) {
                return false;
            }
            int firstColumn = (int) Math.floor(area.getX() / CELL);
            int lastColumn = (int) Math.ceil(area.getRight() / CELL) - 1;
            int firstRow = (int) Math.floor(area.getY() / CELL);
            int lastRow = (int) Math.ceil(area.getBottom() / CELL) - 1;
            for (int row = firstRow; row <= lastRow; row++) {
                for (int column = firstColumn; column <= lastColumn; column++) {
                    if (rows[row].charAt(column) == '#') {
                        return false;
                    }
                }
            }
            return true;
        };
    }

    private static MovementSpace spaceOf(StandableArea terrain) {
        return (current, next) -> terrain.isStandable(next);
    }

    /**
     * Chases until the mob touches the target, checking every tick that it stays on standable
     * ground and out of the target.
     *
     * @return the ticks it took, or -1 if it did not get there in time
     */
    private static int ticksToReach(ChaseStrategy chase, Enemy mob, Hitbox target,
                                    StandableArea terrain, int maxTicks) {
        for (int tick = 0; tick < maxTicks; tick++) {
            if (mob.getHitbox().touches(target)) {
                return tick;
            }
            chase.chase(mob, target, spaceOf(terrain), terrain);
            assertTrue(terrain.isStandable(mob.getHitbox()), "off the ground at tick " + tick);
            assertFalse(mob.getHitbox().overlaps(target), "inside the target at tick " + tick);
        }
        return -1;
    }

    @Test
    void inTheOpenItChasesExactlyLikeHeadingStraightForTheTarget() {
        StandableArea terrain = terrainOf(
                "..........",
                "..........",
                "..........",
                "..........");
        Hitbox target = new Hitbox(250, 70, 40, 40);
        Enemy routed = new Enemy(10, 10, 28, 28, 2);
        Enemy direct = new Enemy(10, 10, 28, 28, 2);
        FlowFieldChase chase = new FlowFieldChase(CELL, 320, 128);
        for (int tick = 0; tick < 50; tick++) {
            chase.chase(routed, target, spaceOf(terrain), terrain);
            direct.pursue(target, spaceOf(terrain));
            assertEquals(direct.getX(), routed.getX(), TOLERANCE);
            assertEquals(direct.getY(), routed.getY(), TOLERANCE);
        }
    }

    @Test
    void walksOutOfCupThatOpensAwayFromTheTarget() {
        StandableArea terrain = terrainOf(
                "..............",
                "..............",
                "...########...",
                "...#......#...",
                "...#......#...",
                "...#......#...",
                "..............",
                "..............");
        // The target is above the cup; the mob starts inside it, so it must leave by the
        // open bottom and walk round a side.
        Hitbox target = new Hitbox(6 * CELL, 0, 40, 40);
        Enemy mob = new Enemy(6 * CELL, 4 * CELL, 28, 28, 2);
        int ticks = ticksToReach(new FlowFieldChase(CELL, 14 * CELL, 8 * CELL), mob, target,
                terrain, 1000);
        assertTrue(ticks > 0, "never reached the target");
    }

    @Test
    void findsTheGapInLongWall() {
        StandableArea terrain = terrainOf(
                "................",
                "................",
                "##############..",
                "................",
                "................");
        Hitbox target = new Hitbox(CELL, 0, 40, 40);
        Enemy mob = new Enemy(CELL, 4 * CELL, 28, 28, 2);
        assertTrue(ticksToReach(new FlowFieldChase(CELL, 16 * CELL, 5 * CELL), mob, target,
                terrain, 1000) > 0);
    }

    @Test
    void routesBigMobsOnlyThroughGapsTheyFit() {
        // The left gap is one tile wide, too narrow for a 40-pixel mob; the right one is two.
        StandableArea terrain = terrainOf(
                "............",
                "............",
                "#.#######..#",
                "............",
                "............");
        Hitbox target = new Hitbox(CELL, 0, 40, 40);
        Enemy mob = new Enemy(CELL, 3 * CELL + 8, 40, 40, 2);
        assertTrue(ticksToReach(new FlowFieldChase(CELL, 12 * CELL, 5 * CELL), mob, target,
                terrain, 1000) > 0);
    }

    @Test
    void anUnreachableTargetIsChasedStraightWithoutLeavingTheGround() {
        StandableArea terrain = terrainOf(
                ".....#....",
                ".....#....",
                ".....#....");
        Hitbox target = new Hitbox(8 * CELL, CELL, 40, 40);
        Enemy mob = new Enemy(0, CELL, 28, 28, 2);
        int ticks = ticksToReach(new FlowFieldChase(CELL, 10 * CELL, 3 * CELL), mob, target,
                terrain, 300);
        assertEquals(-1, ticks);
        // It still pushed up to the wall in the target's direction.
        assertTrue(mob.getX() > 3 * CELL);
    }

    @Test
    void stepsRoundMobBlockingItsNextCell() {
        StandableArea terrain = terrainOf(
                "........",
                "........",
                "######..",
                "........",
                "........");
        Hitbox target = new Hitbox(0, 0, 40, 40);
        // Between cells (6, 4) and (7, 4), so it would first line up with (6, 4) on its left,
        // but another mob is in the way there. It aims at the cell after, (6, 3), instead.
        Enemy mob = new Enemy(6 * CELL + 10, 4 * CELL, 28, 28, 2);
        Hitbox blocker = new Hitbox(6 * CELL + 6, 4 * CELL, 4, 28);
        MovementSpace crowded = (current, next) -> terrain.isStandable(next)
                && !next.overlaps(blocker);
        new FlowFieldChase(CELL, 8 * CELL, 5 * CELL).chase(mob, target, crowded, terrain);
        assertTrue(mob.getY() < 4 * CELL);
        assertTrue(mob.isMoving());
    }

    @Test
    void rejectsSizesThatAreNotPositive() {
        assertThrows(IllegalArgumentException.class, () -> new FlowFieldChase(0, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new FlowFieldChase(32, -1, 100));
        assertThrows(IllegalArgumentException.class,
                () -> new FlowFieldChase(32, 100, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> new FlowFieldChase(32, Double.POSITIVE_INFINITY, 100));
    }

    @Test
    void directChaseIsPlainPursuit() {
        Hitbox target = new Hitbox(200, 0, 40, 40);
        Enemy chased = new Enemy(0, 0, 28, 28, 2);
        Enemy pursuing = new Enemy(0, 0, 28, 28, 2);
        MovementSpace anywhere = (current, next) -> true;
        new DirectChase().chase(chased, target, anywhere, area -> true);
        pursuing.pursue(target, anywhere);
        assertEquals(pursuing.getX(), chased.getX(), TOLERANCE);
    }
}
