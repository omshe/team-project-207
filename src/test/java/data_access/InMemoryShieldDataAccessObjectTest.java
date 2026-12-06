package data_access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.EnemyWave;
import entity.Player;
import entity.Shield;
import org.junit.jupiter.api.Test;

/** Checks that the shield storage shares one shield with the mob waves. */
class InMemoryShieldDataAccessObjectTest {
    /** A missile flying left, so it comes at the front of a holder facing right. */
    private static final double LEFTWARD = -5;

    private final Player player = new Player(0, 0, 48, 4, 10);
    private final Shield shield = new Shield();

    @Test
    void sharesThePlayerAndShieldItWasGiven() {
        InMemoryShieldDataAccessObject shieldData =
                new InMemoryShieldDataAccessObject(player, shield);
        InMemoryEnemyWaveDataAccessObject session =
                new InMemoryEnemyWaveDataAccessObject(player, new EnemyWave(), null, shield);

        assertSame(player, shieldData.getPlayer());
        assertSame(shield, shieldData.getShield());
        assertSame(shield, session.getShield());
    }

    @Test
    void reportsWhetherTheShieldIsUp() {
        InMemoryShieldDataAccessObject shieldData =
                new InMemoryShieldDataAccessObject(player, shield);
        assertFalse(shieldData.isShieldRaised());
        shield.update(true);
        assertTrue(shieldData.isShieldRaised());
    }

    @Test
    void waveSessionWithoutGivenShieldHasOneThatIsNeverRaised() {
        InMemoryEnemyWaveDataAccessObject session =
                new InMemoryEnemyWaveDataAccessObject(player, new EnemyWave());
        assertFalse(session.getShield().isRaised());
        assertFalse(session.getShield().absorb(LEFTWARD, false));
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class,
                () -> new InMemoryShieldDataAccessObject(null, shield));
        assertThrows(NullPointerException.class,
                () -> new InMemoryShieldDataAccessObject(player, null));
        assertThrows(NullPointerException.class,
                () -> new InMemoryEnemyWaveDataAccessObject(player, new EnemyWave(), null, null));
    }
}
