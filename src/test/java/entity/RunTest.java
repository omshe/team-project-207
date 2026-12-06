package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Checks that a run counts its ticks and ends exactly once. */
class RunTest {
    private final RunSummary results = new RunSummary(3, 1, Duration.ofSeconds(5));

    @Test
    void newRunHasNoTimeAndNoResults() {
        Run run = new Run();

        assertEquals(0, run.getTicksSurvived());
        assertFalse(run.isOver());
        assertNull(run.getSummary());
    }

    @Test
    void countsSurvivedTicksUntilItEnds() {
        Run run = new Run();
        run.recordSurvivedTick();
        run.recordSurvivedTick();

        run.end(results);

        assertEquals(2, run.getTicksSurvived());
        assertTrue(run.isOver());
        assertSame(results, run.getSummary());
    }

    @Test
    void endedRunKeepsItsResultsFixed() {
        Run run = new Run();
        run.end(results);

        assertThrows(IllegalStateException.class, () -> run.recordSurvivedTick());
        assertThrows(IllegalStateException.class,
                () -> run.end(new RunSummary(9, 9, Duration.ZERO)));
        assertSame(results, run.getSummary());
        assertEquals(0, run.getTicksSurvived());
    }

    @Test
    void cannotEndWithoutResults() {
        Run run = new Run();

        assertThrows(IllegalArgumentException.class, () -> run.end(null));
        assertFalse(run.isOver());
    }
}
