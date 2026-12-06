package use_case.save_run;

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

/** Exercises save validation and failure recovery without real files or live gameplay. */
class SaveRunInteractorTest {
    private static final int MAXIMUM_HEALTH = 100;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 12345678901L;

    private final RunProgress progress =
            new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
    private final RunProgress previous = new RunProgress("older-run", 1, MAXIMUM_HEALTH, 0);
    private final InMemoryProgress current = new InMemoryProgress(progress);
    private final InMemoryStorage storage = new InMemoryStorage(previous);
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final SaveRunInputBoundary interactor =
            new SaveRunInteractor(current, storage, presenter, MAXIMUM_HEALTH);

    @Test
    void savesCurrentSnapshotWithoutChangingWaveHealthOrTime() {
        interactor.execute(new SaveRunInputData());

        assertSame(progress, storage.saved);
        assertSame(progress, current.progress);
        assertEquals(1, current.readCount);
        assertEquals(1, storage.writeCount);
        assertEquals(1, presenter.successCount);
        assertEquals(0, presenter.failureCount);
        assertNull(presenter.error);
        assertEquals("run-1", presenter.output.getRunId());
        assertEquals(SAVED_WAVE, presenter.output.getWaveNumber());
        assertEquals(SAVED_HEALTH, storage.saved.getHealth());
        assertEquals(SAVED_MILLIS, storage.saved.getElapsedMillis());
    }

    @Test
    void doesNotOverwriteSavedProgressWhenNoRunIsActive() {
        current.progress = null;

        interactor.execute(new SaveRunInputData());

        assertRejectedWithoutWriting("No unfinished run is active.");
    }

    @ParameterizedTest
    @CsvSource({
            "0, A defeated run cannot be saved for continuation.",
            "101, Run health exceeds the current maximum."
    })
    void rejectsUncontinuableHealthWithoutOverwritingPreviousSave(int health, String message) {
        current.progress = new RunProgress("run-1", SAVED_WAVE, health, SAVED_MILLIS);

        interactor.execute(new SaveRunInputData());

        assertRejectedWithoutWriting(message);
    }

    @Test
    void acceptsHealthAtTheConfiguredMaximum() {
        current.progress = new RunProgress("run-1", 1, MAXIMUM_HEALTH, 0);

        interactor.execute(new SaveRunInputData());

        assertSame(current.progress, storage.saved);
        assertEquals(1, presenter.successCount);
    }

    @Test
    void reportsMissingRequestWithoutReadingOrWritingProgress() {
        interactor.execute(null);

        assertEquals(0, current.readCount);
        assertRejectedWithoutWriting("A save request is required.");
    }

    @Test
    void reportsStorageFailureAndAllowsRetryOfTheSameRun() {
        storage.failure = new SaveRunException("Progress could not be stored.");

        interactor.execute(new SaveRunInputData());

        assertSame(previous, storage.saved);
        assertSame(progress, current.progress);
        assertEquals(0, presenter.successCount);
        assertEquals(1, presenter.failureCount);
        assertEquals("Progress could not be stored.", presenter.error);

        storage.failure = null;
        interactor.execute(new SaveRunInputData());

        assertSame(progress, storage.saved);
        assertEquals(1, presenter.successCount);
        assertEquals("run-1", presenter.output.getRunId());
    }

    @Test
    void readsCurrentProgressAgainForEachSave() {
        interactor.execute(new SaveRunInputData());
        RunProgress later = new RunProgress("run-1", SAVED_WAVE + 1,
                SAVED_HEALTH - 1, SAVED_MILLIS + 1);
        current.progress = later;

        interactor.execute(new SaveRunInputData());

        assertSame(later, storage.saved);
        assertEquals("run-1", presenter.output.getRunId());
        assertEquals(later.getWaveNumber(), presenter.output.getWaveNumber());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsInvalidHealthConfiguration(int maximumHealth) {
        assertThrows(IllegalArgumentException.class,
                () -> new SaveRunInteractor(current, storage, presenter, maximumHealth));
    }

    private void assertRejectedWithoutWriting(String message) {
        assertSame(previous, storage.saved);
        assertEquals(0, storage.writeCount);
        assertEquals(0, presenter.successCount);
        assertNull(presenter.output);
        assertEquals(1, presenter.failureCount);
        assertEquals(message, presenter.error);
    }

    /** Supplies a replaceable immutable snapshot of current gameplay. */
    private static final class InMemoryProgress implements SaveRunProgressAccessInterface {
        private RunProgress progress;
        private int readCount;

        private InMemoryProgress(RunProgress progress) {
            this.progress = progress;
        }

        @Override
        public Optional<RunProgress> getCurrentProgress() {
            readCount++;
            return Optional.ofNullable(progress);
        }
    }

    /** Replaces one saved snapshot or reports failure without replacing it. */
    private static final class InMemoryStorage implements SaveRunDataAccessInterface {
        private RunProgress saved;
        private SaveRunException failure;
        private int writeCount;

        private InMemoryStorage(RunProgress saved) {
            this.saved = saved;
        }

        @Override
        public void save(RunProgress progress) throws SaveRunException {
            writeCount++;
            if (failure != null) {
                throw failure;
            }
            saved = progress;
        }
    }

    /** Records success and failure outputs independently. */
    private static final class RecordingPresenter implements SaveRunOutputBoundary {
        private SaveRunOutputData output;
        private String error;
        private int successCount;
        private int failureCount;

        @Override
        public void prepareSuccessView(SaveRunOutputData outputData) {
            output = outputData;
            successCount++;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
            failureCount++;
        }
    }
}
