package use_case.end_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.Run;
import entity.RunTimer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks when a run ends and what it ends with, with in-memory storage and a recording view. */
class EndRunInteractorTest {
    private static final long NANOS_PER_MILLI = 1_000_000;

    private final Player player = new Player(0, 0, 10, 1, 3);
    private final EnemyWave wave = new EnemyWave();
    private final Run run = new Run();
    private final List<EndRunOutputData> shown = new ArrayList<>();
    private RunTimer timer = new RunTimer(0);
    private final EndRunInteractor interactor = new EndRunInteractor(new FakeStorage(),
            outputData -> shown.add(outputData));

    @Test
    void nothingIsShownWhileThePlayerLives() {
        play(Duration.ofSeconds(90));
        tick(90);

        assertTrue(shown.isEmpty());
        assertNull(run.getSummary());
    }

    @Test
    void fallingEndsTheRunWithItsResultsAndShowsThemOnce() {
        Enemy first = new Enemy(0, 0, 10, 10, 2);
        wave.startNextWave(List.of(first));
        first.defeat();
        wave.removeEnemy(first);
        Enemy second = new Enemy(50, 0, 10, 10, 2);
        wave.startNextWave(List.of(second, new Enemy(90, 0, 10, 10, 2)));
        second.defeat();
        play(Duration.ofMillis(3500));

        player.takeDamage(3);
        tick(1);

        assertEquals(1, shown.size());
        EndRunOutputData results = shown.get(0);
        assertEquals(2, results.getEnemiesDefeated());
        assertEquals(1, results.getWavesCleared());
        assertEquals(Duration.ofMillis(3500), results.getTimeSurvived());
        assertEquals(2 * 10 + 100, results.getScore());
        assertTrue(run.isOver());
        assertEquals(results.getScore(), run.getSummary().getScore());
    }

    @Test
    void laterTicksChangeNothingOnceTheRunHasEnded() {
        play(Duration.ofSeconds(10));
        player.takeDamage(3);
        tick(1);
        final Object ended = run.getSummary();

        play(Duration.ofSeconds(5));
        tick(100);

        assertSame(ended, run.getSummary());
        assertEquals(1, shown.size());
        assertEquals(Duration.ofSeconds(10), run.getSummary().getTimeSurvived());
    }

    @Test
    void fallingBeforeTheFirstWaveScoresZero() {
        player.takeDamage(3);
        tick(1);

        EndRunOutputData results = shown.get(0);
        assertEquals(0, results.getEnemiesDefeated());
        assertEquals(0, results.getWavesCleared());
        assertEquals(Duration.ZERO, results.getTimeSurvived());
        assertEquals(0, results.getScore());
    }

    @Test
    void continuedRunCountsTheTimePlayedBeforeItWasSaved() {
        timer = new RunTimer(Duration.ofMinutes(4).toMillis());
        play(Duration.ofSeconds(7));

        player.takeDamage(3);
        tick(1);

        assertEquals(Duration.ofSeconds(4 * 60 + 7), shown.get(0).getTimeSurvived());
    }

    /** Plays for the given active time, as run timing does while the arena shows. */
    private void play(Duration time) {
        timer.resume(0);
        timer.pause(time.toMillis() * NANOS_PER_MILLI);
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            interactor.execute();
        }
    }

    /** In-memory storage holding this test's run, player, wave and clock. */
    private final class FakeStorage implements EndRunDataAccessInterface {
        @Override
        public Run getRun() {
            return run;
        }

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public EnemyWave getEnemyWave() {
            return wave;
        }

        @Override
        public RunTimer getRunTimer() {
            return timer;
        }
    }
}
