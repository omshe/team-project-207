package use_case.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Player;
import entity.RunTimer;
import org.junit.jupiter.api.Test;

/** Tests pause and defeat timing with an authoritative player and a deterministic clock. */
class RunTimingInteractorTest {
    private static final long MILLION = 1_000_000;
    private static final int MAXIMUM_HEALTH = 10;
    private static final long SAVED_MILLIS = 123456;

    private final Player player = new Player(0, 0, 1, 1, MAXIMUM_HEALTH);
    private final RunTimer timer = new RunTimer(SAVED_MILLIS);
    private long now;
    private final RunTimingInputBoundary timing =
            new RunTimingInteractor(player, timer, () -> now);

    @Test
    void countsOnlyActualPlayingTimeAcrossPauseAndResume() {
        now = SAVED_MILLIS * MILLION;
        timing.resume();
        now += MILLION;
        timing.tick();
        now += MILLION;
        timing.pause();
        now += SAVED_MILLIS * MILLION;
        timing.tick();
        timing.resume();
        now += MILLION;
        timing.pause();

        assertEquals(SAVED_MILLIS + 3, timer.getElapsedMillis());
    }

    @Test
    void freezesOnTheDefeatingTickAndCannotResumeAfterDefeat() {
        timing.resume();
        now = MILLION;
        player.takeDamage(MAXIMUM_HEALTH);
        timing.tick();
        now += SAVED_MILLIS * MILLION;
        timing.tick();
        timing.pause();
        timing.resume();
        now += MILLION;
        timing.tick();

        assertEquals(SAVED_MILLIS + 1, timer.getElapsedMillis());
        assertTrue(timer.hasStarted());
    }
}
