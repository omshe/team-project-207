package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Checks that render limits keep their values and refuse ones that could never work. */
class RenderJobLimitsTest {
    private static final Duration SECOND = Duration.ofSeconds(1);

    @Test
    void keepsItsValues() {
        RenderJobLimits limits = new RenderJobLimits(Duration.ofSeconds(30),
                Duration.ofSeconds(120), Duration.ofMillis(1500), 60);

        assertEquals(Duration.ofSeconds(30), limits.getRequestTimeout());
        assertEquals(Duration.ofSeconds(120), limits.getDeadline());
        assertEquals(Duration.ofMillis(1500), limits.getPollInterval());
        assertEquals(60, limits.getMaxPolls());
    }

    @Test
    void refusesDurationsThatAreNotPositive() {
        assertThrows(IllegalArgumentException.class,
                () -> new RenderJobLimits(Duration.ZERO, SECOND, SECOND, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new RenderJobLimits(SECOND, SECOND.negated(), SECOND, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new RenderJobLimits(SECOND, SECOND, null, 1));
    }

    @Test
    void needsAtLeastOneCheck() {
        assertThrows(IllegalArgumentException.class,
                () -> new RenderJobLimits(SECOND, SECOND, SECOND, 0));
    }
}
