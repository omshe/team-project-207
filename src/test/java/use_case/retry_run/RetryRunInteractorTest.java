package use_case.retry_run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;

/**
 * Exercises Retry a Run (README Use Case 13) with an in-memory session and save, and a
 * presenter that records what it is told: the main success scenario and each extension.
 */
class RetryRunInteractorTest {
    private final List<String> steps = new ArrayList<>();
    private final FakeSession session = new FakeSession();
    private boolean saved = true;
    private boolean failRemoval;
    private final RetryRunInputBoundary retry = new RetryRunInteractor(session, () -> {
        steps.add("clear");
        if (failRemoval) {
            throw new RunStorageException("The old save could not be removed.", null);
        }
        saved = false;
    }, new RecordingPresenter());

    @Test
    void preparesFreshRunRemovesOldSaveThenReplacesEndedRun() {
        retry.execute();

        assertEquals(List.of("working", "check", "prepare", "clear", "replace", "success"),
                steps);
        assertEquals(false, saved, "a defeated run is never eligible for Continue");
        assertEquals(1, session.replacements);
    }

    @Test
    void runThatHasNotEndedIsNeverThrownAway() {
        session.ended = false;

        retry.execute();

        assertEquals(List.of("working", "check",
                "fail: " + RetryRunInteractor.NOT_ENDED_MESSAGE), steps);
        assertEquals(true, saved);
        assertEquals(0, session.replacements);
    }

    @Test
    void unpreparableFreshRunLeavesEndedRunAndSaveAlone() {
        session.failPreparation = true;

        retry.execute();

        assertEquals(List.of("working", "check", "prepare",
                "fail: The fresh run could not be prepared."), steps);
        assertEquals(true, saved);
        assertEquals(0, session.replacements);
    }

    @Test
    void anOldSaveThatCannotBeRemovedKeepsTheEndedRunShowing() {
        failRemoval = true;

        retry.execute();

        assertEquals(List.of("working", "check", "prepare", "clear",
                "fail: The old save could not be removed."), steps);
        assertEquals(0, session.replacements);
    }

    @Test
    void failedSwapIsReportedWithoutClaimingSuccess() {
        session.failReplacement = true;

        retry.execute();

        assertEquals(List.of("working", "check", "prepare", "clear", "replace",
                "fail: The fresh run could not be shown."), steps);
    }

    @Test
    void runThatCannotBeInspectedIsLeftAlone() {
        session.failInspection = true;

        retry.execute();

        assertEquals(List.of("working", "check", "fail: The run could not be inspected."),
                steps);
        assertEquals(true, saved);
    }

    @Test
    void retryingAgainAfterFailureCanSucceed() {
        failRemoval = true;
        retry.execute();
        steps.clear();
        failRemoval = false;

        retry.execute();

        assertEquals(List.of("working", "check", "prepare", "clear", "replace", "success"),
                steps);
        assertEquals(1, session.replacements);
    }

    /** An active run that can be told to have ended, and to fail at any step. */
    private final class FakeSession implements RetryRunSessionInterface {
        private boolean ended = true;
        private boolean failInspection;
        private boolean failPreparation;
        private boolean failReplacement;
        private int replacements;

        @Override
        public boolean hasEndedRun() throws RunSessionException {
            steps.add("check");
            if (failInspection) {
                throw new RunSessionException("The run could not be inspected.", null);
            }
            return ended;
        }

        @Override
        public void prepareFreshRun() throws RunSessionException {
            steps.add("prepare");
            if (failPreparation) {
                throw new RunSessionException("The fresh run could not be prepared.", null);
            }
        }

        @Override
        public void replaceEndedRun() throws RunSessionException {
            steps.add("replace");
            if (failReplacement) {
                throw new RunSessionException("The fresh run could not be shown.", null);
            }
            replacements++;
        }
    }

    /** Records each view it is asked to prepare, in order. */
    private final class RecordingPresenter implements RetryRunOutputBoundary {
        @Override
        public void prepareWorkingView() {
            steps.add("working");
        }

        @Override
        public void prepareSuccessView() {
            steps.add("success");
        }

        @Override
        public void prepareFailView(String message) {
            steps.add("fail: " + message);
        }
    }
}
