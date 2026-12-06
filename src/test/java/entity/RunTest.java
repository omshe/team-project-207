package entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Checks that a run ends exactly once and keeps its results. */
class RunTest {
    private final RunSummary results = new RunSummary(3, 1, Duration.ofSeconds(5));

    @Test
    void newRunHasNoResults() {
        Run run = new Run();

        assertFalse(run.isOver());
        assertNull(run.getSummary());
    }

    @Test
    void endingKeepsTheResults() {
        Run run = new Run();

        run.end(results);

        assertTrue(run.isOver());
        assertSame(results, run.getSummary());
    }

    @Test
    void endedRunKeepsItsResultsFixed() {
        Run run = new Run();
        run.end(results);

        assertThrows(IllegalStateException.class,
                () -> run.end(new RunSummary(9, 9, Duration.ZERO)));
        assertSame(results, run.getSummary());
    }

    @Test
    void cannotEndWithoutResults() {
        Run run = new Run();

        assertThrows(IllegalArgumentException.class, () -> run.end(null));
        assertFalse(run.isOver());
    }
}
