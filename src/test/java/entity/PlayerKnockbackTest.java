package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the knockback push and the stun that comes with it. */
class PlayerKnockbackTest {
    private static final double TOLERANCE = 1e-9;

    private final Player player = new Player(100, 100, 48, 4, 10);

    @Test
    void pushIsSpreadEvenlyOverItsTicks() {
        player.knockBack(-1, 0, 32, 4);

        player.move(0, 0);
        assertEquals(92, player.getX(), TOLERANCE);
        player.move(0, 0);
        player.move(0, 0);
        player.move(0, 0);

        assertEquals(68, player.getX(), TOLERANCE);
        assertEquals(100, player.getY(), TOLERANCE);
        assertFalse(player.isStunned());
    }

    @Test
    void onlyTheDirectionOfThePushMatters() {
        player.knockBack(30, 40, 10, 1);

        player.move(0, 0);

        assertEquals(106, player.getX(), TOLERANCE);
        assertEquals(108, player.getY(), TOLERANCE);
    }

    @Test
    void stunnedPlayerIgnoresTheKeysThenGetsControlBack() {
        player.knockBack(0, 1, 8, 2);

        player.move(1, 0);
        player.move(1, 0);
        assertEquals(100, player.getX(), TOLERANCE);
        assertEquals(108, player.getY(), TOLERANCE);
        assertFalse(player.isMoving());
        assertFalse(player.isFacingLeft());

        player.move(1, 0);
        assertEquals(104, player.getX(), TOLERANCE);
        assertTrue(player.isMoving());
    }

    @Test
    void isStunnedUntilThePushEnds() {
        assertFalse(player.isStunned());

        player.knockBack(1, 0, 6, 2);
        assertTrue(player.isStunned());
        player.move(0, 0);
        assertTrue(player.isStunned());
        player.move(0, 0);

        assertFalse(player.isStunned());
    }

    @Test
    void pushFromExactlyOnTopSlidesBackwards() {
        player.knockBack(0, 0, 10, 1);
        player.move(0, 0);
        assertEquals(90, player.getX(), TOLERANCE);

        player.move(-1, 0);
        player.knockBack(0, 0, 10, 1);
        player.move(0, 0);

        assertEquals(96, player.getX(), TOLERANCE);
    }

    @Test
    void newPushReplacesTheOldOne() {
        player.knockBack(1, 0, 40, 4);
        player.move(0, 0);

        player.knockBack(0, -1, 4, 1);
        player.move(0, 0);

        assertEquals(110, player.getX(), TOLERANCE);
        assertEquals(96, player.getY(), TOLERANCE);
        assertFalse(player.isStunned());
    }

    @Test
    void emptyPushDoesNotStun() {
        player.knockBack(1, 0, 0, 5);
        assertFalse(player.isStunned());

        player.knockBack(1, 0, 5, 0);
        assertFalse(player.isStunned());
    }

    @Test
    void defeatedPlayerIsNotPushed() {
        player.takeDamage(10);

        player.knockBack(1, 0, 32, 4);
        player.move(0, 0);

        assertFalse(player.isStunned());
        assertEquals(100, player.getX(), TOLERANCE);
    }

    @Test
    void playerDefeatedMidPushStopsSliding() {
        player.knockBack(1, 0, 32, 4);
        player.move(0, 0);

        player.takeDamage(10);
        player.move(0, 0);

        assertEquals(108, player.getX(), TOLERANCE);
    }

    @Test
    void rejectsInvalidPushes() {
        assertThrows(IllegalArgumentException.class,
                () -> player.knockBack(Double.NaN, 0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> player.knockBack(1, Double.POSITIVE_INFINITY, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> player.knockBack(1, 0, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> player.knockBack(1, 0, 1, -1));
    }
}
