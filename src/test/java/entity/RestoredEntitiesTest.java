package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Checks restoration through constructors while preserving player and wave invariants. */
class RestoredEntitiesTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_ENEMIES = 23;
    private static final int MAXIMUM_HEALTH = 10;
    private static final int PLAYER_SIZE = 48;

    @Test
    void createsFreshLivingPlayerWithoutRestoringCombatEffects() {
        Player player = new Player(0, 0, PLAYER_SIZE, 1, MAXIMUM_HEALTH, SAVED_HEALTH);

        assertEquals(SAVED_HEALTH, player.getHealth());
        assertTrue(player.isAlive());
        assertFalse(player.isMoving());
        assertFalse(player.isStunned());
        assertFalse(player.isFacingLeft());
        player.takeDamage(MAXIMUM_HEALTH);
        player.heal(MAXIMUM_HEALTH);
        assertFalse(player.isAlive());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void refusesInvalidRestoredHealth(int health) {
        assertThrows(IllegalArgumentException.class,
                () -> new Player(0, 0, PLAYER_SIZE, 1, MAXIMUM_HEALTH, health));
    }

    @Test
    void keepsSavedWavePendingUntilSuccessfulSpawnThenProgressesNormally() {
        EnemyWave wave = new EnemyWave(SAVED_WAVE);
        assertFalse(wave.hasStarted());
        assertFalse(wave.isCleared());
        assertFalse(wave.isActive());
        assertEquals(SAVED_WAVE, wave.getWaveNumber());
        assertEquals(SAVED_WAVE, wave.getNextWaveNumber());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> wave.startNextWave(List.of()));
        assertEquals(SAVED_WAVE, wave.getNextWaveNumber());
        Enemy enemy = new Enemy(0, 0, 1, 1, 0);

        wave.startNextWave(List.of(enemy));

        assertEquals(SAVED_WAVE, wave.getWaveNumber());
        assertTrue(wave.hasStarted());
        assertTrue(wave.isActive());
        assertEquals(SAVED_WAVE + 1, wave.getNextWaveNumber());
        wave.removeEnemy(enemy);
        assertTrue(wave.isCleared());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0})
    void rejectsInvalidSavedWave(int wave) {
        assertThrows(IllegalArgumentException.class, () -> new EnemyWave(wave));
    }

    @Test
    void restoredWaveKeepsTheRunsStatisticsBeforeAndAfterTheRestart() {
        EnemyWave wave = new EnemyWave(SAVED_WAVE, SAVED_ENEMIES);
        assertEquals(SAVED_ENEMIES, wave.getEnemiesDefeated());
        assertEquals(SAVED_WAVE - 1, wave.getWavesCleared(), "the waves before the saved one");
        Enemy first = new Enemy(0, 0, 1, 1, 1);
        Enemy second = new Enemy(5, 0, 1, 1, 1);

        wave.startNextWave(List.of(first, second));
        first.defeat();
        wave.removeEnemy(first);

        assertEquals(SAVED_ENEMIES + 1, wave.getEnemiesDefeated());
        assertEquals(SAVED_WAVE - 1, wave.getWavesCleared());
        second.defeat();
        assertEquals(SAVED_ENEMIES + 2, wave.getEnemiesDefeated());
        assertEquals(SAVED_WAVE, wave.getWavesCleared());
    }

    @Test
    void rejectsNegativeSavedEnemiesDefeated() {
        assertThrows(IllegalArgumentException.class, () -> new EnemyWave(SAVED_WAVE, -1));
    }
}
