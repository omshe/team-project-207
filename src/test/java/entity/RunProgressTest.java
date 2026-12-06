package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Checks progress invariants and exact preservation of elapsed time. */
class RunProgressTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 12345678901L;

    @Test
    void retainsRunIdentityWaveHealthAndUnroundedLongElapsedTime() {
        RunProgress progress = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);

        assertEquals("run-1", progress.getRunId());
        assertEquals(SAVED_WAVE, progress.getWaveNumber());
        assertEquals(SAVED_HEALTH, progress.getHealth());
        assertEquals(SAVED_MILLIS, progress.getElapsedMillis());
        assertEquals(0, progress.getEnemiesDefeated(), "no count was kept");
    }

    @Test
    void retainsEnemiesDefeatedAndRefusesNegativeCounts() {
        assertEquals(31, new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS, 31)
                .getEnemiesDefeated());
        assertThrows(IllegalArgumentException.class,
                () -> new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS, -1));
    }

    @Test
    void representsDefeatAndZeroElapsedTimeWithoutAllowingNegativeValues() {
        RunProgress progress = new RunProgress("run-1", 1, 0, 0);

        assertEquals(1, progress.getWaveNumber());
        assertEquals(0, progress.getHealth());
        assertEquals(0, progress.getElapsedMillis());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingRunIdentity(String runId) {
        assertThrows(IllegalArgumentException.class,
                () -> new RunProgress(runId, SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS));
    }

    @ParameterizedTest
    @CsvSource({"0, 42, 100", "-1, 42, 100", "7, -1, 100", "7, 42, -1"})
    void rejectsOutOfRangeProgress(int wave, int health, long elapsedMillis) {
        assertThrows(IllegalArgumentException.class,
                () -> new RunProgress("run-1", wave, health, elapsedMillis));
    }
}
