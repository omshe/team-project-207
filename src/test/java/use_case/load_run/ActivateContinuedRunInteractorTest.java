package use_case.load_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.RunProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.shared.RunActivationInterface;
import use_case.shared.RunSessionException;

/** Checks that continuation cannot show an arena before validated preparation and activation. */
class ActivateContinuedRunInteractorTest {
    private static final int MAXIMUM_HEALTH = 10;
    private static final int WAVE = 7;
    private static final long ELAPSED = 5000;
    private final List<String> events = new ArrayList<>();
    private Optional<RunProgress> saved = Optional.of(new RunProgress("saved", WAVE, 1, ELAPSED));
    private boolean active;
    private boolean failLoad;
    private boolean failPreparation;
    private boolean failActivation;
    private final LoadRunInputBoundary continuation = new ActivateContinuedRunInteractor(() -> {
        events.add("load");
        if (failLoad) {
            throw new LoadRunException("read failed");
        }
        return saved;
    }, progress -> {
        events.add("prepare");
        assertEquals("saved", progress.getRunId());
        assertEquals(WAVE, progress.getWaveNumber());
        assertEquals(1, progress.getHealth());
        assertEquals(ELAPSED, progress.getElapsedMillis());
        if (failPreparation) {
            throw new LoadRunException("prepare failed");
        }
    }, new Activation(), new Output(), MAXIMUM_HEALTH);

    @Test
    void validatesPreparesAndActivatesBeforeSuccess() {
        continuation.execute(new LoadRunInputData());

        assertTrue(active);
        assertEquals(List.of("load", "prepare", "activate", "success"), events);
    }

    @Test
    void missingSaveNeverPreparesOrActivates() {
        saved = Optional.empty();
        continuation.execute(new LoadRunInputData());

        assertFalse(active);
        assertEquals(List.of("load", "unavailable"), events);
    }

    @Test
    void unreadableSaveCannotStartRun() {
        failLoad = true;
        continuation.execute(new LoadRunInputData());

        assertFalse(active);
        assertEquals(List.of("load", "failure"), events);
    }

    @Test
    void preparationFailureDoesNotActivateOrPresentSuccess() {
        failPreparation = true;
        continuation.execute(new LoadRunInputData());

        assertFalse(active);
        assertEquals(List.of("load", "prepare", "failure"), events);
    }

    @Test
    void activationFailureDoesNotPresentSuccessAndCanBeRetried() {
        failActivation = true;
        continuation.execute(new LoadRunInputData());
        assertFalse(active);
        assertEquals(List.of("load", "prepare", "activate", "failure"), events);
        events.clear();
        failActivation = false;
        continuation.execute(new LoadRunInputData());

        assertTrue(active);
        assertEquals(List.of("load", "prepare", "activate", "success"), events);
    }

    @Test
    void repeatedContinueCannotReplaceTheActiveRun() {
        active = true;
        continuation.execute(new LoadRunInputData());

        assertEquals(List.of("failure"), events);
    }

    /** Records session activation separately from loading. */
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

    /** Records terminal continuation outcomes. */
    private final class Output implements LoadRunOutputBoundary {
        @Override
        public void prepareSuccessView(LoadRunOutputData outputData) {
            events.add("success");
        }

        @Override
        public void prepareUnavailableView() {
            events.add("unavailable");
        }

        @Override
        public void prepareFailView(String message) {
            events.add("failure");
        }
    }
}
