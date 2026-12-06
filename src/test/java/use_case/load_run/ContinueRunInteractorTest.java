package use_case.load_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.RunProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Exercises restoration ordering and failure outcomes without files or live screens. */
class ContinueRunInteractorTest {
    private static final int MAXIMUM_HEALTH = 10;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_WAVE = 7;
    private static final long SAVED_MILLIS = 123456;

    private final RecordingOutput output = new RecordingOutput();
    private final List<String> events = new ArrayList<>();
    private RunProgress saved = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
    private RunProgress prepared;

    @Test
    void preparesExactValidatedProgressBeforePublishingSuccess() {
        ContinueRunInteractor interactor = new ContinueRunInteractor(() -> Optional.of(saved),
                progress -> {
                    prepared = progress;
                    events.add("prepared");
                }, output, MAXIMUM_HEALTH);

        interactor.execute(new LoadRunInputData());

        assertEquals(List.of("prepared", "success"), events);
        assertEquals(saved.getRunId(), prepared.getRunId());
        assertEquals(saved.getWaveNumber(), prepared.getWaveNumber());
        assertEquals(saved.getHealth(), prepared.getHealth());
        assertEquals(saved.getElapsedMillis(), prepared.getElapsedMillis());
        assertEquals(SAVED_MILLIS, output.loaded.getElapsedMillis());
    }

    @Test
    void reportsPreparationFailureWithoutPublishingSuccessAndAllowsRetry() {
        ContinueRunInteractor failed = new ContinueRunInteractor(() -> Optional.of(saved),
                progress -> {
                    throw new LoadRunException("Starting position is unavailable.");
                }, output, MAXIMUM_HEALTH);

        failed.execute(new LoadRunInputData());

        assertEquals(List.of("failure"), events);
        assertEquals("Starting position is unavailable.", output.error);
        assertNull(output.loaded);

        new ContinueRunInteractor(() -> Optional.of(saved), progress -> prepared = progress,
                output, MAXIMUM_HEALTH).execute(new LoadRunInputData());

        assertEquals(List.of("failure", "success"), events);
        assertEquals("run-1", prepared.getRunId());
    }

    @Test
    void doesNotPrepareMissingInvalidOrUnreadableSaves() {
        ContinueRunInteractor interactor = new ContinueRunInteractor(
                () -> Optional.ofNullable(saved), progress -> prepared = progress,
                output, MAXIMUM_HEALTH);
        saved = null;
        interactor.execute(new LoadRunInputData());
        saved = new RunProgress("run-1", SAVED_WAVE, 0, SAVED_MILLIS);
        interactor.execute(new LoadRunInputData());
        saved = new RunProgress("run-1", SAVED_WAVE, MAXIMUM_HEALTH + 1, SAVED_MILLIS);
        interactor.execute(new LoadRunInputData());
        new ContinueRunInteractor(() -> {
            throw new LoadRunException("Unreadable save.");
        }, progress -> prepared = progress, output, MAXIMUM_HEALTH)
                .execute(new LoadRunInputData());

        assertNull(prepared);
        assertNull(output.loaded);
        assertEquals(List.of("unavailable", "failure", "failure", "failure"), events);
    }

    /** Records outcome order alongside preparation events. */
    private final class RecordingOutput implements LoadRunOutputBoundary {
        private LoadRunOutputData loaded;
        private String error;

        @Override
        public void prepareSuccessView(LoadRunOutputData outputData) {
            loaded = outputData;
            events.add("success");
        }

        @Override
        public void prepareUnavailableView() {
            events.add("unavailable");
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
            events.add("failure");
        }
    }
}
