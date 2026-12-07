package use_case.save_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.RunProgress;
import entity.RunTimer;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Verifies snapshots use authoritative values from the same completed simulation state. */
class CurrentRunProgressTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 4;
    private static final int MAXIMUM_HEALTH = 10;
    private static final long SAVED_MILLIS = 123456;
    private static final long MILLION = 1_000_000;

    private final Player player = new Player(0, 0, 1, 1, MAXIMUM_HEALTH, SAVED_HEALTH);
    private final RunTimer timer = new RunTimer(SAVED_MILLIS);

    @Test
    void runNeedsIdentity() {
        EnemyWave wave = new EnemyWave();

        assertThrows(IllegalArgumentException.class,
                () -> new CurrentRunProgress(null, player, wave, timer));
        assertThrows(IllegalArgumentException.class,
                () -> new CurrentRunProgress(" ", player, wave, timer));
    }

    @Test
    void unusedMenuSessionHasNoProgressButStartedUnspawnedRunSavesWaveOne() {
        SaveRunProgressAccessInterface source =
                new CurrentRunProgress("run-1", player, new EnemyWave(), timer);
        assertTrue(source.getCurrentProgress().isEmpty());

        timer.resume(0);
        timer.pause(MILLION);
        RunProgress progress = source.getCurrentProgress().orElseThrow();

        assertEquals(1, progress.getWaveNumber());
        assertEquals(SAVED_HEALTH, progress.getHealth());
        assertEquals(SAVED_MILLIS + 1, progress.getElapsedMillis());
        assertEquals("run-1", progress.getRunId());
    }

    @Test
    void retainsPendingSavedWaveAndCapturesSubsequentWaveAndHealTogether() {
        EnemyWave wave = new EnemyWave(SAVED_WAVE);
        SaveRunProgressAccessInterface source =
                new CurrentRunProgress("run-1", player, wave, timer);
        timer.resume(0);
        assertEquals(SAVED_WAVE, source.getCurrentProgress().orElseThrow().getWaveNumber());
        Enemy enemy = new Enemy(0, 0, 1, 1, 0);
        wave.startNextWave(List.of(enemy));
        wave.removeEnemy(enemy);
        assertEquals(SAVED_WAVE, source.getCurrentProgress().orElseThrow().getWaveNumber());
        wave.startNextWave(List.of(enemy));
        player.heal(1);
        timer.pause(MILLION);

        RunProgress progress = source.getCurrentProgress().orElseThrow();

        assertEquals(SAVED_WAVE + 1, progress.getWaveNumber());
        assertEquals(SAVED_HEALTH + 1, progress.getHealth());
        assertEquals(SAVED_MILLIS + 1, progress.getElapsedMillis());
    }

    @Test
    void capturesEnemiesDefeatedIncludingThoseFromBeforeTheContinue() {
        EnemyWave wave = new EnemyWave(SAVED_WAVE, 20);
        Enemy enemy = new Enemy(0, 0, 1, 1, 1);
        wave.startNextWave(List.of(enemy, new Enemy(5, 0, 1, 1, 1)));
        enemy.defeat();
        SaveRunProgressAccessInterface source =
                new CurrentRunProgress("run-1", player, wave, timer);
        timer.resume(0);

        assertEquals(21, source.getCurrentProgress().orElseThrow().getEnemiesDefeated());
    }
}
