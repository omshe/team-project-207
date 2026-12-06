package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the wave's running totals of defeated enemies and cleared waves. */
class EnemyWaveRunStatsTest {

    @Test
    void nothingIsCountedBeforeTheFirstWave() {
        EnemyWave wave = new EnemyWave();

        assertEquals(0, wave.getEnemiesDefeated());
        assertEquals(0, wave.getWavesCleared());
    }

    @Test
    void eachDefeatedEnemyCountsOnceWhetherFadingOrRemoved() {
        Enemy first = enemy();
        Enemy second = enemy();
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(first, second));

        first.defeat();
        first.defeat();
        assertEquals(1, wave.getEnemiesDefeated(), "a fading enemy counts once");

        wave.removeEnemy(first);
        assertEquals(1, wave.getEnemiesDefeated(), "removing it does not count it again");
        wave.removeEnemy(first);
        assertEquals(1, wave.getEnemiesDefeated(), "a second removal changes nothing");
    }

    @Test
    void removingLivingEnemyIsNotCountedAsDefeat() {
        Enemy alive = enemy();
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(alive, enemy()));

        wave.removeEnemy(alive);

        assertEquals(0, wave.getEnemiesDefeated());
    }

    @Test
    void defeatsAddUpAcrossWaves() {
        EnemyWave wave = new EnemyWave();
        clearWave(wave, 3);
        clearWave(wave, 4);
        Enemy fading = enemy();
        wave.startNextWave(List.of(fading, enemy()));
        fading.defeat();

        assertEquals(3 + 4 + 1, wave.getEnemiesDefeated());
    }

    @Test
    void waveCountsAsClearedOnceEveryEnemyIsDefeatedEvenWhileFading() {
        Enemy first = enemy();
        Enemy second = enemy();
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(first, second));
        assertEquals(0, wave.getWavesCleared(), "wave 1 still has living enemies");

        first.defeat();
        assertEquals(0, wave.getWavesCleared());

        second.defeat();
        assertEquals(1, wave.getWavesCleared(), "both are fading, so wave 1 is cleared");

        wave.removeEnemy(first);
        wave.removeEnemy(second);
        assertEquals(1, wave.getWavesCleared());

        wave.startNextWave(List.of(enemy()));
        assertEquals(1, wave.getWavesCleared(), "dying in wave 2 keeps one cleared wave");
    }

    private static void clearWave(EnemyWave wave, int size) {
        List<Enemy> enemies = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            enemies.add(enemy());
        }
        wave.startNextWave(enemies);
        for (Enemy enemy : enemies) {
            enemy.defeat();
            wave.removeEnemy(enemy);
        }
    }

    private static Enemy enemy() {
        return new Enemy(0, 0, 10, 10, 2);
    }
}
