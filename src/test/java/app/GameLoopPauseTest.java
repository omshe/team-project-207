package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.game_over.EndRunController;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import view.KeyboardInput;

/** Runs the real loop thread and counts ticks (one repaint per tick) across a pause. */
class GameLoopPauseTest {
    private static final long WAIT_MILLIS = 2000;
    private static final long PAUSE_MILLIS = 300;
    private static final long RESUMED_MILLIS = 100;
    // 100 ms at 60 ticks/s is about 6 ticks; catching up the 300 ms pause would add about 18.
    private static final int MAX_TICKS_AFTER_RESUME = 15;

    private final AtomicInteger ticks = new AtomicInteger();
    private final GameLoop loop = new GameLoop(
            new GameController(input -> {}),
            new EnemyWaveController(input -> {}),
            new CastSpellController(input -> {}, () -> {}),
            new EndRunController(() -> {}),
            new KeyboardInput(),
            new CountingScreen(ticks));

    @AfterEach
    void tearDown() {
        loop.stop();
    }

    @Test
    void pausingStopsTicksAndResumingContinuesWithoutCatchingUp() throws Exception {
        loop.start();
        waitForTicks(3);

        loop.pause();
        Thread.sleep(RESUMED_MILLIS);   // lets a tick already in progress finish
        int frozen = ticks.get();
        Thread.sleep(PAUSE_MILLIS);
        assertEquals(frozen, ticks.get(), "no ticks while paused");

        loop.resume();
        Thread.sleep(RESUMED_MILLIS);
        int afterResume = ticks.get() - frozen;
        assertTrue(afterResume >= 1, "ticks again after resuming");
        assertTrue(afterResume <= MAX_TICKS_AFTER_RESUME,
                "no burst of catch-up ticks, got " + afterResume);
    }

    private void waitForTicks(int count) throws InterruptedException {
        long deadline = System.currentTimeMillis() + WAIT_MILLIS;
        while (ticks.get() < count && System.currentTimeMillis() < deadline) {
            Thread.sleep(5);
        }
        assertTrue(ticks.get() >= count, "the loop started ticking");
    }

    /** A screen that counts the repaints the loop asks for, one per tick. */
    private static final class CountingScreen extends JPanel {
        private final transient AtomicInteger repaints;

        CountingScreen(AtomicInteger repaints) {
            this.repaints = repaints;
        }

        @Override
        public void repaint() {
            // Swing may repaint during construction, before the counter is set.
            if (repaints != null) {
                repaints.incrementAndGet();
            }
        }
    }
}
