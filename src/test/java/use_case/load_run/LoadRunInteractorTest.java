package use_case.load_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.RunProgress;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Exercises continuation validation and loading failures using an in-memory source. */
class LoadRunInteractorTest {
    private static final int MAXIMUM_HEALTH = 100;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 12345678901L;

    private final InMemoryStorage storage = new InMemoryStorage();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final LoadRunInputBoundary interactor =
            new LoadRunInteractor(storage, presenter, MAXIMUM_HEALTH);

    @Test
    void publishesExactProgressWithoutConsumingItHealingOrAdvancingTheWave() {
        final RunProgress original = storage.saved;

        interactor.execute(new LoadRunInputData());

        assertEquals(1, storage.readCount);
        assertEquals(1, presenter.successCount);
        assertEquals(0, presenter.unavailableCount);
        assertEquals(0, presenter.failureCount);
        assertNull(presenter.error);
        assertEquals("run-1", presenter.output.getRunId());
        assertEquals(SAVED_WAVE, presenter.output.getWaveNumber());
        assertEquals(SAVED_HEALTH, presenter.output.getHealth());
        assertEquals(SAVED_MILLIS, presenter.output.getElapsedMillis());
        assertSame(original, storage.saved);
    }

    @Test
    void treatsMissingProgressAsUnavailableWithoutFailure() {
        storage.saved = null;

        interactor.execute(new LoadRunInputData());

        assertEquals(1, presenter.unavailableCount);
        assertEquals(0, presenter.failureCount);
        assertEquals(0, presenter.successCount);
        assertNull(presenter.output);
        assertNull(presenter.error);
        assertNull(storage.saved);
    }

    @ParameterizedTest
    @CsvSource({
            "0, A defeated run cannot be continued.",
            "101, Saved health exceeds the current maximum."
    })
    void rejectsUncontinuableHealthWithoutChangingTheSave(int health, String message) {
        RunProgress invalid = new RunProgress("run-1", SAVED_WAVE, health, SAVED_MILLIS);
        storage.saved = invalid;

        interactor.execute(new LoadRunInputData());

        assertFailure(message);
        assertSame(invalid, storage.saved);
    }

    @Test
    void acceptsFirstWaveAtFullHealthWithNoElapsedTime() {
        storage.saved = new RunProgress("run-1", 1, MAXIMUM_HEALTH, 0);

        interactor.execute(new LoadRunInputData());

        assertEquals(1, presenter.successCount);
        assertEquals(1, presenter.output.getWaveNumber());
        assertEquals(MAXIMUM_HEALTH, presenter.output.getHealth());
        assertEquals(0, presenter.output.getElapsedMillis());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Saved progress is unreadable.",
            "Saved progress contains invalid values.",
            "Saved progress uses an unsupported format."
    })
    void reportsStorageErrorsWithoutChangingProgressAndAllowsRetry(String message) {
        final RunProgress original = storage.saved;
        storage.failure = new LoadRunException(message);

        interactor.execute(new LoadRunInputData());

        assertFailure(message);
        assertSame(original, storage.saved);

        storage.failure = null;
        interactor.execute(new LoadRunInputData());

        assertEquals(1, presenter.successCount);
        assertEquals("run-1", presenter.output.getRunId());
        assertSame(original, storage.saved);
    }

    @Test
    void rechecksStorageInsteadOfReusingPreviouslyLoadedProgress() {
        interactor.execute(new LoadRunInputData());
        storage.saved = null;

        interactor.execute(new LoadRunInputData());

        assertEquals(1, presenter.successCount);
        assertEquals(1, presenter.unavailableCount);
    }

    @Test
    void reportsMissingRequestWithoutReadingStorage() {
        interactor.execute(null);

        assertFailure("A load request is required.");
        assertEquals(0, storage.readCount);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsInvalidHealthConfiguration(int maximumHealth) {
        assertThrows(IllegalArgumentException.class,
                () -> new LoadRunInteractor(storage, presenter, maximumHealth));
    }

    private void assertFailure(String message) {
        assertEquals(0, presenter.successCount);
        assertEquals(0, presenter.unavailableCount);
        assertEquals(1, presenter.failureCount);
        assertNull(presenter.output);
        assertEquals(message, presenter.error);
    }

    /** Supplies saved progress or an expected loading failure. */
    private static final class InMemoryStorage implements LoadRunDataAccessInterface {
        private RunProgress saved =
                new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
        private LoadRunException failure;
        private int readCount;

        @Override
        public Optional<RunProgress> load() throws LoadRunException {
            readCount++;
            if (failure != null) {
                throw failure;
            }
            return Optional.ofNullable(saved);
        }
    }

    /** Records each of the three possible loading outcomes. */
    private static final class RecordingPresenter implements LoadRunOutputBoundary {
        private LoadRunOutputData output;
        private String error;
        private int successCount;
        private int unavailableCount;
        private int failureCount;

        @Override
        public void prepareSuccessView(LoadRunOutputData outputData) {
            output = outputData;
            successCount++;
        }

        @Override
        public void prepareUnavailableView() {
            unavailableCount++;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
            failureCount++;
        }
    }
}
