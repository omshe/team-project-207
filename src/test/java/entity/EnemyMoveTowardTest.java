package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks how an enemy steps toward a route point chosen by the use case. */
class EnemyMoveTowardTest {
    private static final double TOLERANCE = 1e-9;
    private static final MovementSpace ANYWHERE = (current, next) -> true;

    @Test
    void movesOneSpeedLengthTowardThePoint() {
        Enemy enemy = new Enemy(0, 0, 20, 20, 5);
        enemy.moveToward(30, 40, ANYWHERE);
        // 3-4-5 triangle: a step of 5 goes 3 across and 4 down.
        assertEquals(3, enemy.getX(), TOLERANCE);
        assertEquals(4, enemy.getY(), TOLERANCE);
        assertTrue(enemy.isMoving());
    }

    @Test
    void stopsExactlyOnThePointInsteadOfOvershooting() {
        Enemy enemy = new Enemy(0, 0, 20, 20, 5);
        enemy.moveToward(2, 0, ANYWHERE);
        assertEquals(2, enemy.getX(), TOLERANCE);
        enemy.moveToward(2, 0, ANYWHERE);
        assertEquals(2, enemy.getX(), TOLERANCE);
        assertFalse(enemy.isMoving());
    }

    @Test
    void slidesAlongTheFreeAxisWhenTheDiagonalIsBlocked() {
        Enemy enemy = new Enemy(0, 0, 20, 20, 5);
        // Nothing may go below y = 0, so only the horizontal part of the step is allowed.
        MovementSpace floor = (current, next) -> next.getY() <= 0;
        enemy.moveToward(-30, 40, floor);
        assertEquals(-5, enemy.getX(), TOLERANCE);
        assertEquals(0, enemy.getY(), TOLERANCE);
        assertTrue(enemy.isFacingLeft());
    }

    @Test
    void slidesVerticallyWhenOnlyThatIsAllowed() {
        Enemy enemy = new Enemy(0, 0, 20, 20, 5);
        MovementSpace wall = (current, next) -> next.getX() <= 0;
        enemy.moveToward(30, 40, wall);
        assertEquals(0, enemy.getX(), TOLERANCE);
        assertEquals(5, enemy.getY(), TOLERANCE);
    }

    @Test
    void staysPutWhenEveryStepIsBlocked() {
        Enemy enemy = new Enemy(10, 10, 20, 20, 5);
        enemy.moveToward(50, 50, (current, next) -> false);
        assertEquals(10, enemy.getX(), TOLERANCE);
        assertEquals(10, enemy.getY(), TOLERANCE);
        assertFalse(enemy.isMoving());
    }

    @Test
    void defeatedEnemyDoesNotMove() {
        Enemy enemy = new Enemy(10, 10, 20, 20, 5);
        enemy.defeat();
        enemy.moveToward(50, 50, ANYWHERE);
        assertEquals(10, enemy.getX(), TOLERANCE);
        assertFalse(enemy.isMoving());
    }
}
