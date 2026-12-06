package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import data_access.CachingMapDataAccessObject;
import data_access.FileMapDataAccessObject;
import data_access.FileRunProgressDataAccessObject;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
import entity.Player;
import entity.RunProgress;
import entity.TileMap;
import interface_adapter.game_over.RetryRunPresenter;
import interface_adapter.game_over.RetryRunViewModel;
import interface_adapter.pause.PauseGamePresenter;
import interface_adapter.pause.PauseMenuController;
import interface_adapter.pause.ResumeGamePresenter;
import interface_adapter.run.RunMenuViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.pause_game.PauseGameInteractor;
import use_case.resume_game.ResumeGameInteractor;
import use_case.retry_run.RetryRunInteractor;
import view.GameOverPanel;
import view.GamePanel;
import view.GameWindow;
import view.MapLayer;
import view.PlayerSprite;
import view.ScreenDeck;

/**
 * Retries a real run in a real window: once the wizard falls, Retry retires that run's arena
 * and death screen and starts a fresh run in their place, with the old unfinished save gone.
 */
class RetryRunIntegrationTest {
    private static final String MAP_NAME = "dungeon1.txt";
    private static final int TILE_SIZE = 32;
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int MENU_SCALE = 6;
    private static final long TIMEOUT_SECONDS = 10;
    private static final long POLL_MILLIS = 10;

    @TempDir
    private Path projectDirectory;

    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final RetryRunViewModel retryState = new RetryRunViewModel();
    private final List<RunConfiguration> runs = new ArrayList<>();
    private ScreenDeck deck;
    private GameWindow window;
    private RunWorkspace workspace;

    @BeforeEach
    void openWindow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "requires a display for Swing windows");
        onUi(() -> {
            CachingMapDataAccessObject maps = new CachingMapDataAccessObject(
                    new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
            MapLayer map = new MapBuilder().build(maps, MAP_NAME, TILE_SIZE,
                    message -> fail(message));
            TileMap terrain = maps.load(MAP_NAME);
            ProjectileConfiguration projectiles = Main.createProjectileConfiguration(
                    new FireballSpell(), new CrystalBurstSpell());
            deck = new ScreenDeck(screens);
            window = new GameWindow(deck);
            PauseMenuController pause = new PauseMenuController(
                    new PauseGameInteractor(new PauseGamePresenter(screens)),
                    new ResumeGameInteractor(new ResumeGamePresenter(screens)), () -> {});
            GameOverFeature gameOver = new GameOverFeature(screens, () -> {}, () -> {},
                    retryState, PlayerSprite.wizard(MENU_SCALE));
            workspace = new RunWorkspace(() -> freshRun(terrain, projectiles),
                    new RunRestoration(progress -> freshRun(terrain, projectiles)),
                    run -> new RunSurface(run, terrain, map, projectiles,
                            Main.createMobSprites(), WIDTH, HEIGHT, pause, window, gameOver),
                    deck, screens);
            window.setVisible(true);
            return null;
        });
    }

    @AfterEach
    void closeWindow() throws Exception {
        if (window != null) {
            onUi(() -> {
                workspace.close();
                window.dispose();
                return null;
            });
        }
    }

    @Test
    void retryReplacesFallenRunWithFreshOneAndRemovesItsSave() throws Exception {
        storage().save(new RunProgress("fallen-run", 3, 1, 1000));
        startRunAndFall();
        final GamePanel fallenArena = onUi(() -> showing(GamePanel.class));
        final GameOverPanel fallenScreen = onUi(() -> showing(GameOverPanel.class));

        retry().execute();
        await(() -> screens.getActiveScreen() == Screen.GAME, "The fresh arena did not open");

        assertEquals(2, runs.size(), "a whole new run, not the old one reset");
        Player fresh = runs.get(1).getSession().getPlayer();
        assertEquals(fresh.getMaxHealth(), fresh.getHealth());
        assertTrue(runs.get(1).getSession().getEnemyWave().getWaveNumber() <= 1,
                "the fresh run starts from the first wave");
        assertFalse(Files.exists(projectDirectory.resolve("saves/progress.json")),
                "a defeated run is never eligible for Continue");
        assertFalse(workspace.hasEndedRun());
        assertNotSame(fallenArena, onUi(() -> showing(GamePanel.class)));
        await(() -> deathScreens().size() == 1 && !deathScreens().contains(fallenScreen),
                "the fresh run's death screen did not take the fallen one's place");
        assertEquals("", retryState.getState().getMessage());
    }

    @Test
    void runStillBeingPlayedIsNeverThrownAway() throws Exception {
        onUi(() -> {
            workspace.prepareNewRun();
            workspace.activate();
            return null;
        });

        retry().execute();
        await(() -> retryState.getState().isError(), "Retry did not refuse");

        assertEquals(1, runs.size(), "no fresh run was prepared");
        assertTrue(retryState.getState().getMessage()
                .endsWith(RetryRunInteractor.NOT_ENDED_MESSAGE));
    }

    private RunConfiguration freshRun(TileMap terrain, ProjectileConfiguration projectiles) {
        RunConfiguration run = new RunConfiguration(UUID.randomUUID().toString(), 0,
                Main.createSession(MAP_NAME, terrain), terrain, projectiles, 0, new Random(1),
                Main.createWaveRoster(new Random(1)), () -> System.nanoTime());
        runs.add(run);
        return run;
    }

    /** Starts a run whose wizard has already fallen, so its first tick ends it. */
    private void startRunAndFall() throws Exception {
        onUi(() -> {
            workspace.prepareNewRun();
            workspace.activate();
            // The loop has not started yet, so nothing else touches the player.
            Player player = runs.get(0).getSession().getPlayer();
            player.takeDamage(player.getHealth());
            screens.setActiveScreen(Screen.GAME);
            return null;
        });
        await(() -> screens.getActiveScreen() == Screen.GAME_OVER, "The run did not end");
        assertTrue(workspace.hasEndedRun());
    }

    /** Retry as the application wires it, run here as its persistence worker would. */
    private RetryRunInteractor retry() {
        return new RetryRunInteractor(workspace, storage(), new RetryRunPresenter(retryState,
                new RunMenuViewModel(), screens, command -> SwingUtilities.invokeLater(command)));
    }

    private FileRunProgressDataAccessObject storage() {
        return new FileRunProgressDataAccessObject(projectDirectory);
    }

    private <T extends Component> T showing(Class<T> type) {
        for (Component component : components(deck)) {
            if (type.isInstance(component) && component.isShowing()) {
                return type.cast(component);
            }
        }
        return null;
    }

    private List<GameOverPanel> deathScreens() {
        List<GameOverPanel> screensFound = new ArrayList<>();
        for (Component component : components(deck)) {
            if (GameOverPanel.class.isInstance(component)) {
                screensFound.add(GameOverPanel.class.cast(component));
            }
        }
        return screensFound;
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

    private <T> T onUi(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
