package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the knockback push and the stun that comes with it. */
class PlayerKnockbackTest {
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(30, 20);
    /** Water fills column 2 (x 64..96) of a 128 x 96 map. */
    private static final TileMap WATER_COLUMN = TestTerrain.fromRows(
            "1101",
            "1101",
            "1101");
    private static final double TOLERANCE = 1e-9;

    private final Player player = new Player(100, 100, 48, 4, 10);

    @Test
    void pushIsSpreadEvenlyOverItsTicks() {
        player.knockBack(-1, 0, 32, 4);

        player.move(0, 0, OPEN_GROUND);
        assertEquals(92, player.getX(), TOLERANCE);
        player.move(0, 0, OPEN_GROUND);
        player.move(0, 0, OPEN_GROUND);
        player.move(0, 0, OPEN_GROUND);

        assertEquals(68, player.getX(), TOLERANCE);
        assertEquals(100, player.getY(), TOLERANCE);
        assertFalse(player.isStunned());
    }

    @Test
    void onlyTheDirectionOfThePushMatters() {
        player.knockBack(30, 40, 10, 1);

        player.move(0, 0, OPEN_GROUND);

        assertEquals(106, player.getX(), TOLERANCE);
        assertEquals(108, player.getY(), TOLERANCE);
    }

    @Test
    void stunnedPlayerIgnoresTheKeysThenGetsControlBack() {
        player.knockBack(0, 1, 8, 2);

        player.move(1, 0, OPEN_GROUND);
        player.move(1, 0, OPEN_GROUND);
        assertEquals(100, player.getX(), TOLERANCE);
        assertEquals(108, player.getY(), TOLERANCE);
        assertFalse(player.isMoving());
        assertFalse(player.isFacingLeft());

        player.move(1, 0, OPEN_GROUND);
        assertEquals(104, player.getX(), TOLERANCE);
        assertTrue(player.isMoving());
    }

    @Test
    void isStunnedUntilThePushEnds() {
        assertFalse(player.isStunned());

        player.knockBack(1, 0, 6, 2);
        assertTrue(player.isStunned());
        player.move(0, 0, OPEN_GROUND);
        assertTrue(player.isStunned());
        player.move(0, 0, OPEN_GROUND);

        assertFalse(player.isStunned());
    }

    @Test
    void pushFromExactlyOnTopSlidesBackwards() {
        player.knockBack(0, 0, 10, 1);
        player.move(0, 0, OPEN_GROUND);
        assertEquals(90, player.getX(), TOLERANCE);

        player.move(-1, 0, OPEN_GROUND);
        player.knockBack(0, 0, 10, 1);
        player.move(0, 0, OPEN_GROUND);

        assertEquals(96, player.getX(), TOLERANCE);
    }

    @Test
    void newPushReplacesTheOldOne() {
        player.knockBack(1, 0, 40, 4);
        player.move(0, 0, OPEN_GROUND);

        player.knockBack(0, -1, 4, 1);
        player.move(0, 0, OPEN_GROUND);

        assertEquals(110, player.getX(), TOLERANCE);
        assertEquals(96, player.getY(), TOLERANCE);
        assertFalse(player.isStunned());
    }

    @Test
    void pushStopsFlushAgainstWaterButLastsItsFullTime() {
        Player nearWater = new Player(40, 32, 16, 4, 10);
        nearWater.knockBack(1, 0, 32, 4);

        nearWater.move(0, 0, WATER_COLUMN);
        assertEquals(48, nearWater.getX(), TOLERANCE);
        nearWater.move(0, 0, WATER_COLUMN);
        nearWater.move(0, 0, WATER_COLUMN);
        assertEquals(48, nearWater.getX(), TOLERANCE);
        assertTrue(nearWater.isStunned(), "pressed against the water, the push still lasts");

        nearWater.move(0, 0, WATER_COLUMN);
        assertFalse(nearWater.isStunned());
        assertEquals(48, nearWater.getX(), TOLERANCE);
        assertEquals(32, nearWater.getY(), TOLERANCE);
    }

    @Test
    void diagonalPushSlidesAlongWater() {
        Player nearWater = new Player(44, 40, 16, 4, 10);
        nearWater.knockBack(3, 4, 10, 1);

        nearWater.move(0, 0, WATER_COLUMN);

        assertEquals(48, nearWater.getX(), TOLERANCE);
        assertEquals(48, nearWater.getY(), TOLERANCE);
    }

    @Test
    void pushStopsAtTheMapEdge() {
        Player nearEdge = new Player(8, 100, 48, 4, 10);
        nearEdge.knockBack(-1, 0, 32, 4);

        for (int tick = 0; tick < 4; tick++) {
            nearEdge.move(0, 0, OPEN_GROUND);
        }

        assertEquals(0, nearEdge.getX(), TOLERANCE);
        assertFalse(nearEdge.isStunned());
    }

    @Test
    void emptyPushDoesNotStun() {
        player.knockBack(1, 0, 0, 5);
        assertFalse(player.isStunned());

        player.knockBack(1, 0, 5, 0);
        assertFalse(player.isStunned());
    }

    @Test
    void pushOnItsOwnStunsButDoesNotHurt() {
        player.knockBack(1, 0, 32, 4);

        assertTrue(player.isStunned());
        assertFalse(player.isHurt());
    }

    @Test
    void landedHitRemovesHealthAndHurtsForTheWholePush() {
        player.takeHit(2, 1, 0, 32, 2);

        assertEquals(8, player.getHealth());
        assertTrue(player.isHurt());
        player.move(0, 0, OPEN_GROUND);
        assertTrue(player.isHurt());
        player.move(0, 0, OPEN_GROUND);
        assertFalse(player.isHurt(), "the hurt ends with the push");
        assertEquals(132, player.getX(), TOLERANCE);
    }

    @Test
    void harmlessPushReplacingHitEndsTheHurt() {
        player.takeHit(1, 1, 0, 32, 4);

        player.knockBack(-1, 0, 32, 4);

        assertTrue(player.isStunned());
        assertFalse(player.isHurt());
    }

    @Test
    void hitWithNoDamageOrNoPushDoesNotHurt() {
        player.takeHit(0, 1, 0, 32, 4);
        assertFalse(player.isHurt());

        Player unpushed = new Player(0, 0, 48, 4, 10);
        unpushed.takeHit(1, 1, 0, 0, 0);
        assertEquals(9, unpushed.getHealth());
        assertFalse(unpushed.isHurt());
    }

    @Test
    void hitRejectsNegativeDamage() {
        assertThrows(IllegalArgumentException.class, () -> player.takeHit(-1, 1, 0, 1, 1));
    }

    @Test
    void rejectedHitChangesNothing() {
        assertThrows(IllegalArgumentException.class, () -> player.takeHit(3, 1, 0, -1, 4));
        assertThrows(IllegalArgumentException.class, () -> player.takeHit(3, Double.NaN, 0, 32,
                4));
        assertThrows(IllegalArgumentException.class, () -> player.takeHit(3, 1, 0, 32, -1));

        assertEquals(10, player.getHealth());
        assertFalse(player.isStunned());
        assertFalse(player.isHurt());
    }

    @Test
    void defeatedPlayerIsNotPushed() {
        player.takeDamage(10);

        player.knockBack(1, 0, 32, 4);
        player.move(0, 0, OPEN_GROUND);

        assertFalse(player.isStunned());
        assertEquals(100, player.getX(), TOLERANCE);
    }

    @Test
    void playerDefeatedMidPushStopsSliding() {
        player.knockBack(1, 0, 32, 4);
        player.move(0, 0, OPEN_GROUND);

        player.takeDamage(10);
        player.move(0, 0, OPEN_GROUND);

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
