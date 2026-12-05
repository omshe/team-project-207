package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the health a wave says clearing it earns. */
class EnemyWaveClearHealTest {
    private static List<Enemy> oneSlime() {
        return List.of(new Enemy(0, 0, 56, 34, 1.8));
    }

    @Test
    void noWaveAndUnpricedWavesEarnNothing() {
        EnemyWave wave = new EnemyWave();
        assertEquals(0, wave.getClearHeal());

        wave.startNextWave(oneSlime());

        assertEquals(0, wave.getClearHeal());
    }

    @Test
    void waveKeepsItsHealUntilTheNextOneStarts() {
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(oneSlime(), 3);
        for (Enemy enemy : wave.getActiveEnemies()) {
            wave.removeEnemy(enemy);
        }
        assertEquals(3, wave.getClearHeal());

        wave.startNextWave(oneSlime(), 1);

        assertEquals(1, wave.getClearHeal());
    }

    @Test
    void negativeHealIsRejected() {
        EnemyWave wave = new EnemyWave();

        assertThrows(IllegalArgumentException.class, () -> wave.startNextWave(oneSlime(), -1));
        assertEquals(0, wave.getWaveNumber());
    }
}
