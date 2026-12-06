package use_case.end_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.Run;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks how a run is timed and ended, with in-memory storage and a recording presenter. */
class EndRunInteractorTest {
    private static final int TICKS_PER_SECOND = 60;

    private final Player player = new Player(0, 0, 10, 1, 3);
    private final EnemyWave wave = new EnemyWave();
    private final Run run = new Run();
    private final List<EndRunOutputData> shown = new ArrayList<>();
    private final EndRunInteractor interactor = new EndRunInteractor(new FakeStorage(),
            outputData -> shown.add(outputData), TICKS_PER_SECOND);

    @Test
    void eachTickTheAlivePlayerSurvivesCountsAndNothingIsShown() {
        tick(90);

        assertEquals(90, run.getTicksSurvived());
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
        tick(3 * TICKS_PER_SECOND + 30);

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
        tick(10);
        player.takeDamage(3);
        tick(1);
        final Object ended = run.getSummary();

        tick(100);

        assertSame(ended, run.getSummary());
        assertEquals(1, shown.size());
        assertEquals(10, run.getTicksSurvived());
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
    void rejectsNonPositiveTickRate() {
        assertThrows(IllegalArgumentException.class,
                () -> new EndRunInteractor(new FakeStorage(), outputData -> {}, 0));
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            interactor.execute();
        }
    }

    /** In-memory storage holding this test's run, player and wave. */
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
    }
}
