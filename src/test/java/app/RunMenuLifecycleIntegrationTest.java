package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import data_access.CachingMapDataAccessObject;
import data_access.FileMapDataAccessObject;
import data_access.FileRunProgressDataAccessObject;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
import entity.RunProgress;
import entity.TileMap;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.EnemySprite;
import view.GamePanel;
import view.GameWindow;
import view.MapLayer;

/** Exercises the actual window controls and background persistence using isolated save files. */
class RunMenuLifecycleIntegrationTest {
    private static final String MAP_NAME = "dungeon1.txt";
    private static final int TILE_SIZE = 32;
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int MAXIMUM_HEALTH = 10;
    private static final int MENU_SCALE = 6;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 4;
    private static final long SAVED_MILLIS = 123456;
    private static final long TIMEOUT_SECONDS = 10;
    private static final long POLL_MILLIS = 10;

    @TempDir
    private Path projectDirectory;

    private final List<GameWindow> windows = new ArrayList<>();
    private final RunProgress original = new RunProgress(
            "saved-run", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
    private GameWindow window;

    @BeforeEach
    void requireDisplay() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "requires a display for Swing windows");
    }

    @AfterEach
    void closeOwnedWindows() throws Exception {
        if (!windows.isEmpty()) {
            onUi(() -> {
                for (GameWindow owned : windows) {
                    owned.dispose();
                }
                return null;
            });
        }
    }

    @Test
    void newRunSavesOnRepeatedWindowCloseWithoutChangingWindowDimensions() throws Exception {
        open();
        assertFalse(onUi(() -> button("Continue").isEnabled()));
        assertEquals(WIDTH, onUi(() -> window.getContentPane().getWidth()));
        assertEquals(HEIGHT, onUi(() -> window.getContentPane().getHeight()));
        click("New Run");
        await(() -> arena() != null, "New run did not appear");

        requestClose();
        awaitClosed();

        RunProgress saved = storage().load().orElseThrow();
        assertEquals(1, saved.getWaveNumber());
        assertEquals(MAXIMUM_HEALTH, saved.getHealth());
        assertTrue(saved.getElapsedMillis() >= 0);
    }

    @Test
    void pausedQuitAndFreshWindowContinuationPreserveWaveHealthAndIdentity() throws Exception {
        storage().save(original);
        open();
        click("Continue");
        await(() -> arena() != null, "Continued arena did not appear");
        pause();

        click("Quit");
        awaitClosed();

        RunProgress firstSave = storage().load().orElseThrow();
        assertContinuedProgress(firstSave);
        open();
        click("Continue");
        await(() -> arena() != null, "Relaunched arena did not appear");
        requestClose();
        awaitClosed();
        RunProgress secondSave = storage().load().orElseThrow();
        assertContinuedProgress(secondSave);
        assertTrue(secondSave.getElapsedMillis() >= firstSave.getElapsedMillis());
    }

    @Test
    void cancellationAndMenuExitPreserveSaveWhileConfirmedReplacementStartsFresh()
            throws Exception {
        storage().save(original);
        final String previous = Files.readString(savePath());
        open();
        click("New Run");
        click("Cancel");
        click("Exit");
        awaitClosed();
        assertEquals(previous, Files.readString(savePath()));

        open();
        click("New Run");
        click("Replace saved run");
        await(() -> arena() != null, "Replacement run did not start");
        assertFalse(Files.exists(savePath()));
        requestClose();
        awaitClosed();

        RunProgress replacement = storage().load().orElseThrow();
        assertNotEquals(original.getRunId(), replacement.getRunId());
        assertEquals(1, replacement.getWaveNumber());
        assertEquals(MAXIMUM_HEALTH, replacement.getHealth());
    }

    @Test
    void corruptSaveSurvivesCancellationAndRefreshDetectsRepairedSave() throws Exception {
        Files.createDirectories(savePath().getParent());
        Files.writeString(savePath(), "broken");
        open();
        assertFalse(onUi(() -> button("Continue").isEnabled()));
        click("New Run");
        click("Cancel");
        assertEquals("broken", Files.readString(savePath()));

        storage().save(original);
        click("Check save again");
        await(() -> button("Continue").isEnabled(), "Repaired save was not detected");
        requestClose();
        awaitClosed();

        assertEquals(SAVED_MILLIS, storage().load().orElseThrow().getElapsedMillis());
        assertContinuedProgress(storage().load().orElseThrow());
    }

    @Test
    void failedQuitPreservesPreviousSaveAndWindowUntilRetrySucceeds() throws Exception {
        storage().save(original);
        Path directory = savePath().getParent();
        assumeTrue(Files.getFileAttributeView(directory, PosixFileAttributeView.class) != null);
        Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(directory);
        open();
        click("Continue");
        await(() -> arena() != null, "Continued arena did not appear");
        pause();
        final String previous = Files.readString(savePath());
        try {
            Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("r-x------"));
            assumeFalse(Files.isWritable(directory), "current user bypasses write permissions");

            click("Quit");
            await(() -> button("Retry save and exit") != null
                    && button("Retry save and exit").isEnabled(), "Save failure was not shown");

            assertTrue(onUi(() -> window.isDisplayable()));
            assertEquals(previous, Files.readString(savePath()));
        } finally {
            Files.setPosixFilePermissions(directory, permissions);
        }
        click("Retry save and exit");
        awaitClosed();
        assertContinuedProgress(storage().load().orElseThrow());
    }

    private void open() throws Exception {
        window = onUi(() -> {
            final List<Window> previous = Arrays.asList(Window.getWindows());
            CachingMapDataAccessObject maps = new CachingMapDataAccessObject(
                    new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
            final MapLayer map = new MapBuilder().build(maps, MAP_NAME, TILE_SIZE,
                    message -> fail(message));
            final TileMap terrain = maps.load(MAP_NAME);
            Map<String, EnemySprite> sprites = Main.createMobSprites();
            int defeatTicks = 0;
            for (EnemySprite sprite : sprites.values()) {
                defeatTicks = Math.max(defeatTicks, sprite.getDeathAnimationTicks());
            }
            ProjectileConfiguration projectiles = Main.createProjectileConfiguration(
                    new FireballSpell(), new CrystalBurstSpell());
            new RunApplication(MAP_NAME, terrain, map, projectiles, sprites, defeatTicks,
                    WIDTH, HEIGHT, MAXIMUM_HEALTH, MENU_SCALE, projectDirectory).show();
            return Arrays.stream(Window.getWindows())
                    .filter(candidate -> GameWindow.class.isInstance(candidate)
                            && !previous.contains(candidate))
                    .map(candidate -> GameWindow.class.cast(candidate)).findFirst().orElseThrow();
        });
        windows.add(window);
        await(() -> button("New Run") != null && button("New Run").isEnabled(),
                "Menu did not settle");
    }

    private void click(String label) throws Exception {
        await(() -> button(label) != null && button(label).isEnabled(), label + " is unavailable");
        onUi(() -> {
            button(label).doClick(0);
            return null;
        });
    }

    private void pause() throws Exception {
        onUi(() -> {
            GamePanel panel = arena();
            panel.getActionMap().get("pause").actionPerformed(new ActionEvent(panel, 0, "pause"));
            return null;
        });
        await(() -> button("Quit") != null && button("Quit").isEnabled(), "Pause menu not shown");
    }

    private void requestClose() throws Exception {
        onUi(() -> {
            window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
            window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
            return null;
        });
    }

    private void awaitClosed() throws Exception {
        await(() -> !window.isDisplayable(), "Window remained open after successful exit");
    }

    private void await(Callable<Boolean> condition, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (System.nanoTime() < deadline) {
            if (onUi(condition)) {
                return;
            }
            Thread.sleep(POLL_MILLIS);
        }
        fail(message);
    }

    private JButton button(String label) {
        return components(window).stream().filter(item -> JButton.class.isInstance(item))
                .map(item -> JButton.class.cast(item))
                .filter(button -> button.isShowing() && label.equals(button.getText()))
                .findFirst().orElse(null);
    }

    private GamePanel arena() {
        return components(window).stream().filter(item -> GamePanel.class.isInstance(item))
                .map(item -> GamePanel.class.cast(item)).filter(panel -> panel.isShowing())
                .findFirst().orElse(null);
    }

    private List<Component> components(Container container) {
        List<Component> result = new ArrayList<>();
        for (Component component : container.getComponents()) {
            result.add(component);
            if (Container.class.isInstance(component)) {
                result.addAll(components(Container.class.cast(component)));
            }
        }
        return result;
    }

    private <T> T onUi(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private void assertContinuedProgress(RunProgress progress) {
        assertEquals(original.getRunId(), progress.getRunId());
        assertEquals(SAVED_WAVE, progress.getWaveNumber());
        assertEquals(SAVED_HEALTH, progress.getHealth());
        assertTrue(progress.getElapsedMillis() >= SAVED_MILLIS);
    }

    private FileRunProgressDataAccessObject storage() {
        return new FileRunProgressDataAccessObject(projectDirectory);
    }

    private Path savePath() {
        return projectDirectory.resolve("saves/progress.json");
    }
}
