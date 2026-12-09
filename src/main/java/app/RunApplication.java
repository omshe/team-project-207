package app;

import data_access.FileRunProgressDataAccessObject;
import entity.TileMap;
import interface_adapter.game_over.RetryRunPresenter;
import interface_adapter.game_over.RetryRunViewModel;
import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.main_menu.MainMenuController;
import interface_adapter.pause.PauseGamePresenter;
import interface_adapter.pause.PauseMenuController;
import interface_adapter.pause.ResumeGamePresenter;
import interface_adapter.run.DefeatCleanupPresenter;
import interface_adapter.run.ExitRunPresenter;
import interface_adapter.run.NewRunPresenter;
import interface_adapter.run.RunLoadPresenter;
import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuViewModel;
import interface_adapter.run.RunTaskQueue;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundViewModel;
import interface_adapter.tutorial.CloseTutorialPresenter;
import interface_adapter.tutorial.OpenTutorialPresenter;
import interface_adapter.tutorial.TutorialController;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import use_case.load_run.ActivateContinuedRunInteractor;
import use_case.load_run.LoadRunInteractor;
import use_case.pause_game.PauseGameInteractor;
import use_case.read_tutorial.CloseTutorialInteractor;
import use_case.read_tutorial.OpenTutorialInteractor;
import use_case.resume_game.ResumeGameInteractor;
import use_case.retry_run.RetryRunInteractor;
import use_case.save_run.DefeatCleanupInteractor;
import use_case.save_run.ExitRunInteractor;
import use_case.shared.RunDefeatOutputBoundary;
import use_case.start_run.NewRunInteractor;
import view.EnemySprite;
import view.GameWindow;
import view.MainMenuPanel;
import view.MapLayer;
import view.MusicPlayer;
import view.PausePanel;
import view.PlayerSprite;
import view.RunCleanupPanel;
import view.RunExitPanel;
import view.RunMenuPanel;
import view.ScreenDeck;
import view.TutorialPanel;

/** Wires run persistence into the existing title, tutorial, pause, and gameplay screens. */
final class RunApplication {
    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final ScreenDeck deck = new ScreenDeck(screens);
    private final SoundViewModel sounds = new SoundViewModel();
    private final RunMenuViewModel menuState = new RunMenuViewModel();
    private final LoadRunViewModel savedState = new LoadRunViewModel();
    private final RetryRunViewModel retryState = new RetryRunViewModel();
    private final Executor ui = command -> SwingUtilities.invokeLater(command);
    private final ExecutorService worker = Executors.newSingleThreadExecutor(command -> {
        Thread thread = new Thread(command, "run-persistence");
        thread.setDaemon(true);
        return thread;
    });
    private final RunMenuController controller;
    private final GameWindow window;
    private final PauseMenuController pause;
    private final GameOverFeature gameOver;
    private final Optional<MusicPlayer> music;

    /**
     * Assembles the application with saves in the working directory, playing {@code audio}.
     *
     * @param mapName the starting map's resource name
     * @param terrain the loaded terrain for that map
     * @param map the drawn layer of that map
     * @param projectiles the projectile registries for the run's spells
     * @param sprites each mob kind's artwork, by type ID
     * @param defeatTicks how many ticks a defeated mob stays in the wave before it is removed
     * @param width the screen width, in pixels
     * @param height the screen height, in pixels
     * @param maximumHealth positive health limit that loaded saves are checked against
     * @param menuScale how many times larger than its sprite the main menu draws the wizard
     * @param audio the sounds and music to play
     */
    RunApplication(String mapName, TileMap terrain, MapLayer map,
                   ProjectileConfiguration projectiles, Map<String, EnemySprite> sprites,
                   int defeatTicks, int width, int height, int maximumHealth, int menuScale,
                   AudioFeature audio) {
        this(mapName, terrain, map, projectiles, sprites, defeatTicks, width, height,
                maximumHealth, menuScale, Path.of("."), audio);
    }

    /**
     * Assembles a silent application with saves beneath the supplied project directory.
     *
     * @param mapName the starting map's resource name
     * @param terrain the loaded terrain for that map
     * @param map the drawn layer of that map
     * @param projectiles the projectile registries for the run's spells
     * @param sprites each mob kind's artwork, by type ID
     * @param defeatTicks how many ticks a defeated mob stays in the wave before it is removed
     * @param width the screen width, in pixels
     * @param height the screen height, in pixels
     * @param maximumHealth positive health limit that loaded saves are checked against
     * @param menuScale how many times larger than its sprite the main menu draws the wizard
     * @param projectDirectory directory containing the project's saves directory
     */
    RunApplication(String mapName, TileMap terrain, MapLayer map,
                   ProjectileConfiguration projectiles, Map<String, EnemySprite> sprites,
                   int defeatTicks, int width, int height, int maximumHealth, int menuScale,
                   Path projectDirectory) {
        this(mapName, terrain, map, projectiles, sprites, defeatTicks, width, height,
                maximumHealth, menuScale, projectDirectory, AudioFeature.silent());
    }

    private RunApplication(String mapName, TileMap terrain, MapLayer map,
                           ProjectileConfiguration projectiles, Map<String, EnemySprite> sprites,
                           int defeatTicks, int width, int height, int maximumHealth,
                           int menuScale, Path projectDirectory, AudioFeature audio) {
        FileRunProgressDataAccessObject storage =
                new FileRunProgressDataAccessObject(projectDirectory);
        RunTaskQueue tasks = new RunTaskQueue(worker,
                busy -> ui.execute(() -> menuState.setBusy(busy)));
        DefeatCleanupInteractor cleanup = new DefeatCleanupInteractor(storage,
                new DefeatCleanupPresenter(menuState, ui));
        RunDefeatOutputBoundary defeat = () -> tasks.submitEvent(() -> cleanup.execute());
        RunRestoration restoration = new RunRestoration(progress -> new RunConfiguration(
                progress.getRunId(), progress.getElapsedMillis(),
                Main.createRestoredSession(mapName, terrain, progress), terrain, projectiles,
                defeatTicks, new Random(), Main.createWaveRoster(new Random()),
                () -> System.nanoTime(), defeat, sounds));
        RunWorkspace workspace = new RunWorkspace(() -> new RunConfiguration(
                UUID.randomUUID().toString(), 0, Main.createSession(mapName, terrain),
                terrain, projectiles, defeatTicks, new Random(),
                Main.createWaveRoster(new Random()), () -> System.nanoTime(), defeat, sounds),
                restoration, run -> createSurface(run, terrain, map, projectiles, sprites,
                        width, height), deck, screens);
        LoadRunPresenter loadDisplay = new LoadRunPresenter(savedState);
        controller = new RunMenuController(tasks,
                new NewRunInteractor(storage, workspace, workspace,
                        new NewRunPresenter(menuState, screens, ui)),
                new LoadRunInteractor(storage,
                        new RunLoadPresenter(loadDisplay, menuState, screens, ui, false),
                        maximumHealth),
                new ActivateContinuedRunInteractor(storage, workspace, workspace,
                        new RunLoadPresenter(loadDisplay, menuState, screens, ui, true),
                        maximumHealth),
                new ExitRunInteractor(workspace, storage, storage,
                        new ExitRunPresenter(menuState, screens, ui), maximumHealth), cleanup,
                new RetryRunInteractor(workspace, storage,
                        new RetryRunPresenter(retryState, menuState, screens, ui)));
        pause = new PauseMenuController(
                new PauseGameInteractor(new PauseGamePresenter(screens)),
                new ResumeGameInteractor(new ResumeGamePresenter(screens)),
                () -> controller.exit());
        // The death screen's Quit exits like the pause menu's: a defeated run's save is removed.
        // Its Retry waits behind any persistence work, like the title menu's choices.
        PlayerSprite menuWizard = PlayerSprite.wizard(menuScale);
        gameOver = new GameOverFeature(screens, () -> controller.exit(),
                () -> controller.retryRun(), retryState, menuWizard);
        // Tutorial touches no saved progress, so it skips the persistence queue; the menu
        // still disables it with the other choices while that queue is busy.
        MainMenuPanel menu = new MainMenuPanel(new MainMenuController(
                () -> controller.newRun(), () -> controller.exit(),
                new OpenTutorialInteractor(new OpenTutorialPresenter(screens))), menuWizard,
                width, height);
        deck.addScreen(Screen.MAIN_MENU, new RunMenuPanel(menu, controller, menuState, savedState));
        deck.addScreen(Screen.TUTORIAL, new TutorialPanel(new TutorialController(
                new CloseTutorialInteractor(new CloseTutorialPresenter(screens))), width, height));
        JPanel emptyArena = new JPanel();
        emptyArena.setPreferredSize(new Dimension(width, height));
        deck.addScreen(Screen.GAME, emptyArena);
        deck.addOverlay(Screen.PAUSED, Screen.GAME, new PausePanel(pause));
        deck.addScreen(Screen.PERSISTENCE, new RunExitPanel(controller, menuState));
        JPanel content = new JPanel(new BorderLayout());
        content.add(deck, BorderLayout.CENTER);
        content.add(new RunCleanupPanel(controller, menuState), BorderLayout.SOUTH);
        music = audio.connect(screens, sounds);
        window = new GameWindow(content);
        window.installExitHandler(controller);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                workspace.close();
                worker.shutdown();
                gameOver.close();
            }
        });
    }

    void show() {
        window.setVisible(true);
        deck.showActiveScreen();
        music.ifPresent(player -> player.playForActiveScreen());
        controller.refresh();
    }

    private RunSurface createSurface(RunConfiguration run, TileMap terrain, MapLayer map,
                                     ProjectileConfiguration projectiles,
                                     Map<String, EnemySprite> sprites, int width, int height) {
        return new RunSurface(run, terrain, map, projectiles, sprites,
                width, height, pause, window, gameOver);
    }
}
