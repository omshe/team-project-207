package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks actual elapsed time, stopped intervals, precision, and terminal timing. */
class RunTimerTest {
    private static final long MILLION = 1_000_000;
    private static final long SAVED_MILLIS = 123456;

    @Test
    void excludesMenuTimeAndRetainsSavedTimeUntilGameplayBegins() {
        RunTimer timer = new RunTimer(SAVED_MILLIS);
        timer.advance(MILLION);
        timer.pause(MILLION);

        assertFalse(timer.hasStarted());
        assertEquals(SAVED_MILLIS, timer.getElapsedMillis());

        timer.resume(MILLION);
        timer.advance(MILLION + MILLION);

        assertTrue(timer.hasStarted());
        assertEquals(SAVED_MILLIS + 1, timer.getElapsedMillis());
    }

    @Test
    void measuresRealIntervalsRatherThanCountingCalls() {
        RunTimer timer = new RunTimer(0);
        timer.resume(0);
        timer.advance(MILLION);
        timer.advance(MILLION);
        timer.advance(SAVED_MILLIS * MILLION);

        assertEquals(SAVED_MILLIS, timer.getElapsedMillis());
    }

    @Test
    void excludesPausesAndKeepsFractionsAcrossRepeatedResumeRequests() {
        RunTimer timer = new RunTimer(SAVED_MILLIS);
        long halfMilli = MILLION / 2;
        timer.resume(0);
        timer.resume(halfMilli);
        timer.pause(halfMilli);
        timer.pause(SAVED_MILLIS * MILLION);
        timer.resume(SAVED_MILLIS * MILLION);
        timer.advance(SAVED_MILLIS * MILLION + halfMilli);

        assertEquals(SAVED_MILLIS + 1, timer.getElapsedMillis());
    }

    @Test
    void freezesPermanentlyAfterFinishing() {
        RunTimer timer = new RunTimer(0);
        timer.resume(0);
        timer.finish(MILLION);
        timer.resume(SAVED_MILLIS * MILLION);
        timer.finish(SAVED_MILLIS * MILLION + MILLION);

        assertEquals(1, timer.getElapsedMillis());
    }

    @Test
    void acceptsSignedClockOriginsAndNanoTimeWrap() {
        RunTimer timer = new RunTimer(0);
        long origin = Long.MAX_VALUE - MILLION;
        timer.resume(origin);
        timer.advance(origin + MILLION + MILLION);

        assertEquals(2, timer.getElapsedMillis());
    }

    @Test
    void doesNotOverflowThePersistedMillisecondRange() {
        RunTimer timer = new RunTimer(Long.MAX_VALUE);
        timer.resume(0);
        timer.advance(MILLION);

        assertEquals(Long.MAX_VALUE, timer.getElapsedMillis());
    }

    @Test
    void rejectsNegativeTotalsAndBackwardActiveSamples() {
        assertThrows(IllegalArgumentException.class, () -> new RunTimer(-1));
        RunTimer timer = new RunTimer(0);
        timer.resume(MILLION);

        assertThrows(IllegalArgumentException.class, () -> timer.advance(0));
        assertEquals(0, timer.getElapsedMillis());
    }
}
