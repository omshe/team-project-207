package use_case.save_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.RunProgress;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;

/** Checks exit snapshot reuse, storage failures, and defeated-run invalidation without I/O. */
class ExitRunInteractorTest {
    private static final int MAXIMUM_HEALTH = 10;
    private static final int WAVE = 7;
    private static final long ELAPSED = 123456;
    private RunProgress current = new RunProgress("active", WAVE, 1, ELAPSED);
    private RunProgress saved = new RunProgress("previous", 1, MAXIMUM_HEALTH, 0);
    private int freezes;
    private int writes;
    private int removals;
    private boolean failFreeze;
    private boolean failSave;
    private boolean failRemoval;
    private final Output output = new Output();
    private final ExitRunInputBoundary exit = new ExitRunInteractor(() -> {
        freezes++;
        if (failFreeze) {
            throw new RunSessionException("freeze failed", null);
        }
        return Optional.ofNullable(current);
    }, progress -> {
        writes++;
        if (failSave) {
            throw new SaveRunException("write failed");
        }
        saved = progress;
    }, () -> {
        removals++;
        if (failRemoval) {
            throw new RunStorageException("remove failed", null);
        }
        saved = null;
    }, output, MAXIMUM_HEALTH);

    @Test
    void freezesSavesAndClosesOnceForRepeatedExitRequests() {
        exit.execute();
        exit.execute();

        assertSame(current, saved);
        assertEquals(1, freezes);
        assertEquals(1, writes);
        assertEquals(0, removals);
        assertEquals(1, output.closes);
        assertEquals(1, output.working);
    }

    @Test
    void menuExitLeavesPreviousSaveUntouched() {
        RunProgress previous = saved;
        current = null;

        exit.execute();

        assertSame(previous, saved);
        assertEquals(0, writes);
        assertEquals(0, removals);
        assertEquals(1, output.closes);
    }

    @Test
    void failedWriteKeepsPreviousSaveAndRetriesExactlyTheFrozenProgress() {
        final RunProgress frozen = current;
        RunProgress previous = saved;
        failSave = true;

        exit.execute();

        assertSame(previous, saved);
        assertEquals(0, output.closes);
        assertTrue(output.failed);
        current = new RunProgress("changed", WAVE + 1, MAXIMUM_HEALTH, ELAPSED + 1);
        failSave = false;
        exit.execute();

        assertSame(frozen, saved);
        assertEquals(1, freezes);
        assertEquals(1, output.closes);
    }

    @Test
    void failedSnapshotNeverWritesOrClosesAndCanBeRetried() {
        failFreeze = true;
        exit.execute();
        assertEquals(0, writes);
        assertEquals(0, output.closes);
        assertTrue(output.failed);

        failFreeze = false;
        exit.execute();

        assertSame(current, saved);
        assertEquals(1, output.closes);
    }

    @Test
    void defeatedExitRemovesOldSaveAndNeverWritesZeroHealth() {
        current = new RunProgress("active", WAVE, 0, ELAPSED);
        exit.execute();

        assertEquals(1, removals);
        assertEquals(0, writes);
        assertEquals(1, output.closes);
        assertFalse(output.failed);
    }

    @Test
    void defeatedExitCannotCloseUntilOldSaveRemovalSucceeds() {
        current = new RunProgress("active", WAVE, 0, ELAPSED);
        RunProgress previous = saved;
        failRemoval = true;
        exit.execute();

        assertSame(previous, saved);
        assertEquals(0, output.closes);
        assertTrue(output.failed);
        failRemoval = false;
        exit.execute();

        assertEquals(1, output.closes);
        assertEquals(0, writes);
        assertEquals(1, freezes);
    }

    @Test
    void invalidHealthCannotOverwritePreviousSave() {
        RunProgress previous = saved;
        current = new RunProgress("active", WAVE, MAXIMUM_HEALTH + 1, ELAPSED);
        exit.execute();

        assertSame(previous, saved);
        assertEquals(0, writes);
        assertEquals(0, output.closes);
        assertTrue(output.failed);
    }

    /** Records exit progress and terminal outcomes. */
    private static final class Output implements ExitRunOutputBoundary {
        private int working;
        private int closes;
        private boolean failed;

        @Override
        public void prepareWorkingView() {
            working++;
        }

        @Override
        public void prepareSuccessView() {
            closes++;
        }

        @Override
        public void prepareFailView(String message) {
            failed = true;
        }
    }
}
