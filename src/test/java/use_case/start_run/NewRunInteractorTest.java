package use_case.start_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.shared.RunActivationInterface;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;

/** Checks replacement consent and startup failures with in-memory lifecycle boundaries. */
class NewRunInteractorTest {
    private final List<String> events = new ArrayList<>();
    private boolean saved;
    private boolean active;
    private boolean failCheck;
    private boolean failRemoval;
    private boolean failPreparation;
    private boolean failActivation;
    private final NewRunInputBoundary start = new NewRunInteractor(new Storage(), () -> {
        events.add("prepare");
        if (failPreparation) {
            throw new RunSessionException("prepare failed", null);
        }
    }, new Activation(), new Output());

    @Test
    void missingSaveStartsFreshWithoutConfirmationOrDeletion() {
        start.execute(new NewRunInputData(false));

        assertTrue(active);
        assertEquals(List.of("working", "check", "prepare", "activate", "success"), events);
    }

    @Test
    void existingDataRequiresConfirmationBeforeAnyMutation() {
        saved = true;
        start.execute(new NewRunInputData(false));

        assertTrue(saved);
        assertFalse(active);
        assertEquals(List.of("working", "check", "confirm"), events);
        events.clear();
        start.execute(new NewRunInputData(true));

        assertFalse(saved);
        assertTrue(active);
        assertEquals(List.of("working", "check", "prepare", "clear", "activate", "success"),
                events);
    }

    @Test
    void unsolicitedConfirmationStillRequiresReplacementPrompt() {
        saved = true;
        start.execute(new NewRunInputData(true));

        assertTrue(saved);
        assertFalse(active);
        assertEquals("confirm", events.get(events.size() - 1));
    }

    @Test
    void cancelledChoiceDoesNotStartAnythingAndAnotherPlayAsksAgain() {
        saved = true;
        start.execute(new NewRunInputData(false));
        // Cancellation only refreshes availability; it does not submit a confirmed request.
        events.clear();
        start.execute(new NewRunInputData(false));

        assertEquals(List.of("working", "check", "confirm"), events);
        assertTrue(saved);
        assertFalse(active);
    }

    @Test
    void cannotDeterminePresenceDoesNotPrepareDeleteOrStart() {
        failCheck = true;
        start.execute(new NewRunInputData(false));

        assertEquals(List.of("working", "check", "failure"), events);
        assertFalse(active);
    }

    @Test
    void preparationFailurePreservesConfirmedOldSave() {
        saved = true;
        start.execute(new NewRunInputData(false));
        events.clear();
        failPreparation = true;
        start.execute(new NewRunInputData(true));

        assertTrue(saved);
        assertFalse(active);
        assertEquals(List.of("working", "check", "prepare", "failure"), events);
    }

    @Test
    void removalFailureDoesNotActivateAndCanBeRetriedAfterConfirmation() {
        saved = true;
        start.execute(new NewRunInputData(false));
        failRemoval = true;
        start.execute(new NewRunInputData(true));

        assertTrue(saved);
        assertFalse(active);
        failRemoval = false;
        start.execute(new NewRunInputData(false));
        assertFalse(active);
        start.execute(new NewRunInputData(true));
        assertTrue(active);
        assertFalse(saved);
    }

    @Test
    void activationFailureIsPresentedWithoutReportingSuccess() {
        failActivation = true;
        start.execute(new NewRunInputData(false));

        assertFalse(active);
        assertEquals(List.of("working", "check", "prepare", "activate", "failure"), events);
    }

    @Test
    void repeatedPlayCannotReplaceAnActiveRun() {
        start.execute(new NewRunInputData(false));
        events.clear();
        start.execute(new NewRunInputData(false));

        assertTrue(active);
        assertEquals(List.of("failure"), events);
    }

    @Test
    void missingRequestIsReportedWithoutStorageAccess() {
        start.execute(null);

        assertEquals(List.of("failure"), events);
    }

    /** Records presence and removal independently of session preparation. */
    private final class Storage implements NewRunDataAccessInterface {
        @Override
        public boolean hasSavedProgress() throws RunStorageException {
            events.add("check");
            if (failCheck) {
                throw new RunStorageException("check failed", null);
            }
            return saved;
        }

        @Override
        public void clear() throws RunStorageException {
            events.add("clear");
            if (failRemoval) {
                throw new RunStorageException("clear failed", null);
            }
            saved = false;
        }
    }

    /** Tracks activation separately from preparation and storage. */
    private final class Activation implements RunActivationInterface {
        @Override
        public boolean hasActiveRun() {
            return active;
        }

        @Override
        public void activate() throws RunSessionException {
            events.add("activate");
            if (failActivation) {
                throw new RunSessionException("activate failed", null);
            }
            active = true;
        }
    }

    /** Records each distinct menu outcome. */
    private final class Output implements NewRunOutputBoundary {
        @Override
        public void prepareWorkingView() {
            events.add("working");
        }

        @Override
        public void prepareConfirmationView() {
            events.add("confirm");
        }

        @Override
        public void prepareSuccessView() {
            events.add("success");
        }

        @Override
        public void prepareFailView(String message) {
            events.add("failure");
        }
    }
}
