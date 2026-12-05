package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileRunProgressDataAccessObject;
import entity.RunProgress;
import interface_adapter.load_run.LoadRunController;
import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.save_run.SaveRunController;
import interface_adapter.save_run.SaveRunPresenter;
import interface_adapter.save_run.SaveRunViewModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.load_run.LoadRunInteractor;
import use_case.save_run.SaveRunInteractor;

/** Wires save and load boundaries to real file storage without opening game screens. */
class RunProgressPersistenceIntegrationTest {
    private static final int MAXIMUM_HEALTH = 100;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 123456;

    @TempDir
    private Path projectDirectory;

    @Test
    void savesThroughTheControllerAndLoadsThroughFreshObjects() {
        RunProgress progress = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
        SaveRunViewModel saveViewModel = new SaveRunViewModel();
        SaveRunController saveController = new SaveRunController(new SaveRunInteractor(
                () -> Optional.of(progress), new FileRunProgressDataAccessObject(projectDirectory),
                new SaveRunPresenter(saveViewModel), MAXIMUM_HEALTH));

        saveController.save();

        assertTrue(saveViewModel.getState().isSaved());
        assertTrue(Files.isRegularFile(projectDirectory.resolve("saves/progress.json")));
        LoadRunViewModel loadViewModel = new LoadRunViewModel();
        LoadRunController loadController = new LoadRunController(new LoadRunInteractor(
                new FileRunProgressDataAccessObject(projectDirectory),
                new LoadRunPresenter(loadViewModel), MAXIMUM_HEALTH));

        loadController.load();

        assertTrue(loadViewModel.getState().isAvailable());
        assertEquals(SAVED_WAVE, loadViewModel.getState().getWaveNumber());
        assertEquals(SAVED_HEALTH, loadViewModel.getState().getHealth());
        assertEquals("0:02:03", loadViewModel.getState().getElapsedTime());
    }

    @Test
    void clearsContinueAfterCorruptionAndRecoversAfterExplicitSave() throws IOException {
        RunProgress progress = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
        FileRunProgressDataAccessObject storage =
                new FileRunProgressDataAccessObject(projectDirectory);
        SaveRunViewModel saveViewModel = new SaveRunViewModel();
        SaveRunController saveController = new SaveRunController(new SaveRunInteractor(
                () -> Optional.of(progress), storage,
                new SaveRunPresenter(saveViewModel), MAXIMUM_HEALTH));
        LoadRunViewModel loadViewModel = new LoadRunViewModel();
        LoadRunController loadController = new LoadRunController(new LoadRunInteractor(
                storage, new LoadRunPresenter(loadViewModel), MAXIMUM_HEALTH));
        saveController.save();
        loadController.load();
        assertTrue(loadViewModel.getState().isAvailable());

        Path savePath = projectDirectory.resolve("saves/progress.json");
        Files.writeString(savePath, "{incomplete");
        loadController.load();

        assertFalse(loadViewModel.getState().isAvailable());
        assertEquals(0, loadViewModel.getState().getWaveNumber());
        assertTrue(loadViewModel.getState().getMessage().startsWith("Unable to load progress:"));
        assertEquals("{incomplete", Files.readString(savePath));

        saveController.save();
        loadController.load();

        assertTrue(saveViewModel.getState().isSaved());
        assertTrue(loadViewModel.getState().isAvailable());
        assertEquals("", loadViewModel.getState().getMessage());
    }
}
