package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the player's health and what defeat stops it from doing. */
class PlayerHealthTest {
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(30, 20);

    @Test
    void startsAtFullHealthAndDefaultsToTen() {
        Player standard = new Player(0, 0, 48, 4);
        Player sturdy = new Player(0, 0, 48, 4, 25);

        assertEquals(Player.DEFAULT_MAX_HEALTH, standard.getHealth());
        assertEquals(10, standard.getMaxHealth());
        assertEquals(25, sturdy.getHealth());
        assertEquals(25, sturdy.getMaxHealth());
        assertTrue(sturdy.isAlive());
    }

    @Test
    void damageLowersHealth() {
        Player player = new Player(0, 0, 48, 4, 10);

        player.takeDamage(1);
        player.takeDamage(2);

        assertEquals(7, player.getHealth());
        assertTrue(player.isAlive());
    }

    @Test
    void healthStopsAtZeroAndThePlayerIsDefeated() {
        Player player = new Player(0, 0, 48, 4, 10);

        player.takeDamage(12);

        assertEquals(0, player.getHealth());
        assertFalse(player.isAlive());
    }

    @Test
    void defeatedPlayerDoesNotMove() {
        Player player = new Player(100, 100, 48, 4, 1);
        player.takeDamage(1);

        player.move(1, 0, OPEN_GROUND);

        assertEquals(100, player.getX());
        assertEquals(100, player.getY());
        assertFalse(player.isMoving());
    }

    @Test
    void playerWalkingWhenDefeatedStopsWalking() {
        Player player = new Player(100, 100, 48, 4, 1);
        player.move(1, 0, OPEN_GROUND);

        player.takeDamage(1);

        assertFalse(player.isMoving());
    }

    @Test
    void healingRestoresHealthButNeverPastTheMaximum() {
        Player player = new Player(0, 0, 48, 4, 10);

        player.takeDamage(5);
        assertEquals(3, player.heal(3));
        assertEquals(8, player.getHealth());
        assertEquals(2, player.heal(3));
        assertEquals(10, player.getHealth());
        assertEquals(0, player.heal(3));
        assertEquals(10, player.getHealth());
    }

    @Test
    void ninthPointHealsByOne() {
        Player player = new Player(0, 0, 48, 4, 10);
        player.takeDamage(1);

        assertEquals(1, player.heal(3));
        assertEquals(10, player.getHealth());
    }

    @Test
    void defeatedPlayerCannotBeHealed() {
        Player player = new Player(0, 0, 48, 4, 10);
        player.takeDamage(10);

        assertEquals(0, player.heal(3));
        assertFalse(player.isAlive());
    }

    @Test
    void rejectsNegativeHealing() {
        Player player = new Player(0, 0, 48, 4, 10);

        assertThrows(IllegalArgumentException.class, () -> player.heal(-1));
    }

    @Test
    void rejectsNegativeDamageAndTooLittleHealth() {
        Player player = new Player(0, 0, 48, 4);

        assertThrows(IllegalArgumentException.class, () -> player.takeDamage(-1));
        assertThrows(IllegalArgumentException.class, () -> new Player(0, 0, 48, 4, 0));
    }
}
