package use_case.save_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Player;
import entity.RunTimer;
import org.junit.jupiter.api.Test;
import use_case.shared.RunStorageException;
import use_case.shared.RunTimingInteractor;

/** Exercises automatic defeat invalidation and explicit retry without files or Swing. */
class DefeatCleanupInteractorTest {
    private boolean saved = true;
    private boolean failRemoval;
    private int removals;
    private int successes;
    private int failures;
    private final DefeatCleanupInputBoundary cleanup = new DefeatCleanupInteractor(() -> {
        removals++;
        if (failRemoval) {
            throw new RunStorageException("remove failed", null);
        }
        saved = false;
    }, new Output());

    @Test
    void clearsPreviousContinuationDataOnlyAfterTheFirstDefeatingTick() {
        Player player = new Player(0, 0, 1, 1, 1);
        RunTimingInteractor timing = new RunTimingInteractor(player, new RunTimer(0),
                () -> 0, () -> cleanup.execute());
        timing.resume();
        timing.tick();
        assertTrue(saved);
        assertEquals(0, removals);

        player.takeDamage(1);
        timing.tick();
        timing.tick();
        timing.resume();
        timing.pause();

        assertFalse(saved);
        assertEquals(1, removals);
        assertEquals(1, successes);
        assertEquals(0, failures);
    }

    @Test
    void failedCleanupReportsFailureAndManualRetryRemovesTheOldSave() {
        failRemoval = true;
        cleanup.execute();
        assertTrue(saved);
        assertEquals(1, failures);
        assertEquals(0, successes);

        failRemoval = false;
        cleanup.execute();

        assertFalse(saved);
        assertEquals(1, successes);
    }

    @Test
    void alreadyMissingProgressStillReportsSuccessfulCleanup() {
        saved = false;
        cleanup.execute();

        assertFalse(saved);
        assertEquals(1, successes);
        assertEquals(0, failures);
    }

    /** Counts cleanup outcomes. */
    private final class Output implements DefeatCleanupOutputBoundary {
        @Override
        public void prepareSuccessView() {
            successes++;
        }

        @Override
        public void prepareFailView(String message) {
            failures++;
        }
    }
}
