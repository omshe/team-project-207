package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Checks the score formula and the rules every run summary keeps. */
class RunSummaryTest {

    @Test
    void scoreIsTenPerEnemyPlusOneHundredPerWave() {
        RunSummary summary = new RunSummary(27, 5, Duration.ofSeconds(222));

        assertEquals(27 * 10 + 5 * 100, summary.getScore());
        assertEquals(27, summary.getEnemiesDefeated());
        assertEquals(5, summary.getWavesCleared());
        assertEquals(Duration.ofSeconds(222), summary.getTimeSurvived());
    }

    @Test
    void emptyRunScoresZero() {
        assertEquals(0, new RunSummary(0, 0, Duration.ZERO).getScore());
    }

    @Test
    void scoreDoesNotOverflowForHugeCounts() {
        RunSummary summary = new RunSummary(Integer.MAX_VALUE, Integer.MAX_VALUE,
                Duration.ZERO);

        assertEquals((long) Integer.MAX_VALUE * 110, summary.getScore());
    }

    @Test
    void rejectsNegativeCountsAndMissingOrNegativeTime() {
        assertThrows(IllegalArgumentException.class,
                () -> new RunSummary(-1, 0, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new RunSummary(0, -1, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new RunSummary(0, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new RunSummary(0, 0, Duration.ofSeconds(-1)));
    }
}
