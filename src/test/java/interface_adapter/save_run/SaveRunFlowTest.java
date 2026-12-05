package interface_adapter.save_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.RunProgress;
import interface_adapter.load_run.LoadRunController;
import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.load_run.LoadRunDataAccessInterface;
import use_case.load_run.LoadRunInteractor;
import use_case.save_run.SaveRunDataAccessInterface;
import use_case.save_run.SaveRunException;
import use_case.save_run.SaveRunInputData;
import use_case.save_run.SaveRunInteractor;

/** Connects save and load controllers, use cases, and presenters using one in-memory save. */
class SaveRunFlowTest {
    private static final int MAXIMUM_HEALTH = 100;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 123456;
    private static final int TWO_REQUESTS = 2;

    @Test
    void savesAndLoadsAnUnfinishedRunThroughFreshAdapters() {
        RunProgress progress = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
        InMemoryStorage storage = new InMemoryStorage();
        SaveRunViewModel saveViewModel = new SaveRunViewModel();
        SaveRunController saveController = new SaveRunController(new SaveRunInteractor(
                () -> Optional.of(progress), storage,
                new SaveRunPresenter(saveViewModel), MAXIMUM_HEALTH));

        saveController.save();

        assertTrue(saveViewModel.getState().isSaved());
        assertSame(progress, storage.saved);
        LoadRunViewModel loadViewModel = new LoadRunViewModel();
        LoadRunController loadController = new LoadRunController(new LoadRunInteractor(
                storage, new LoadRunPresenter(loadViewModel), MAXIMUM_HEALTH));

        loadController.load();

        assertTrue(loadViewModel.getState().isAvailable());
        assertEquals(SAVED_WAVE, loadViewModel.getState().getWaveNumber());
        assertEquals(SAVED_HEALTH, loadViewModel.getState().getHealth());
        assertEquals("0:02:03", loadViewModel.getState().getElapsedTime());
        assertEquals(SAVED_MILLIS, storage.saved.getElapsedMillis());
        assertEquals("run-1", storage.saved.getRunId());

        storage.saved = null;
        loadController.load();

        assertFalse(loadViewModel.getState().isAvailable());
        assertEquals("No unfinished run is available.", loadViewModel.getState().getMessage());
    }

    @Test
    void reportsWriteFailureThroughTheControllerAndKeepsPreviousProgressLoadable() {
        InMemoryStorage storage = new InMemoryStorage();
        RunProgress previous = new RunProgress("older-run", 1, MAXIMUM_HEALTH, 0);
        storage.saved = previous;
        storage.writeFailure = new SaveRunException("Storage unavailable.");
        RunProgress current = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
        SaveRunViewModel saveViewModel = new SaveRunViewModel();
        SaveRunController controller = new SaveRunController(new SaveRunInteractor(
                () -> Optional.of(current), storage,
                new SaveRunPresenter(saveViewModel), MAXIMUM_HEALTH));

        controller.save();

        assertFalse(saveViewModel.getState().isSaved());
        assertEquals("Unable to save progress: Storage unavailable.",
                saveViewModel.getState().getMessage());
        assertSame(previous, storage.load().orElseThrow());

        storage.writeFailure = null;
        controller.save();

        assertTrue(saveViewModel.getState().isSaved());
        assertSame(current, storage.load().orElseThrow());
    }

    @Test
    void forwardsOneImmutableRequestForEachSaveAction() {
        List<SaveRunInputData> requests = new ArrayList<>();
        SaveRunController controller = new SaveRunController(input -> requests.add(input));

        controller.save();
        controller.save();

        assertEquals(TWO_REQUESTS, requests.size());
        for (SaveRunInputData request : requests) {
            assertNotNull(request);
        }
    }

    /** Implements both narrow storage interfaces without accessing files. */
    private static final class InMemoryStorage
            implements SaveRunDataAccessInterface, LoadRunDataAccessInterface {
        private RunProgress saved;
        private SaveRunException writeFailure;

        @Override
        public void save(RunProgress progress) throws SaveRunException {
            if (writeFailure != null) {
                throw writeFailure;
            }
            saved = progress;
        }

        @Override
        public Optional<RunProgress> load() {
            return Optional.ofNullable(saved);
        }
    }
}
