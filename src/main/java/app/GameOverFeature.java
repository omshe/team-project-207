package app;

import data_access.DevMiniToolsRunCardRenderer;
import data_access.InMemoryRunDataAccessObject;
import data_access.LocalRunCardFileWriter;
import data_access.RenderJobLimits;
import interface_adapter.game_over.EndRunController;
import interface_adapter.game_over.EndRunPresenter;
import interface_adapter.game_over.GameOverController;
import interface_adapter.game_over.RetryRunViewModel;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.game_over.SaveRunCardPresenter;
import interface_adapter.screen.ScreenViewModel;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import use_case.end_run.EndRunInteractor;
import use_case.quit_game.QuitGameInputBoundary;
import use_case.retry_run.RetryRunInputBoundary;
import use_case.save_run_card.RunCardRenderer;
import use_case.save_run_card.SaveRunCardInteractor;
import view.ArenaSnapshot;
import view.GameOverPanel;
import view.GameOverScene;
import view.GamePanel;
import view.PlayerSprite;
import view.RunCardDestinationChooser;
import view.SwingRunCardDestinationChooser;

/**
 * Assembles each run's death screen: End a Run, which shows the run's results once the player
 * falls, and Save Run Card behind it. Every run, new or continued, gets its own use cases and
 * view models over its own run data, so a card only ever shows the run it was made for. Retry
 * and Quit are the application's own lifecycle requests, shared by every run's death screen.
 *
 * <p>The runs share one DevMiniTools renderer and one daemon worker thread, which does all the
 * waiting for a render so Swing never blocks. Having one worker also means no two saves ever
 * overlap. They also share one painted death scene, which is costly to build.
 */
final class GameOverFeature {
    // Save Run Card, rendered by DevMiniTools: 10 s to connect, 30 s for any one response
    // (body included), and 120 s for the whole render (submit, wait for the job, download),
    // checking the job every 1.5 s at most 60 times. These are our limits, not the service's;
    // tune them after testing.
    private static final int RUN_CARD_CONNECT_SECONDS = 10;
    private static final int RUN_CARD_REQUEST_SECONDS = 30;
    private static final int RUN_CARD_DEADLINE_SECONDS = 120;
    private static final int RUN_CARD_POLL_MILLIS = 1500;
    private static final int RUN_CARD_MAX_POLLS = 60;

    private final ScreenViewModel screens;
    private final QuitGameInputBoundary quit;
    private final RetryRunInputBoundary retry;
    private final RetryRunViewModel retryState;
    private final GameOverScene scene;
    private final RunCardRenderer renderer;
    private final LocalRunCardFileWriter writer = new LocalRunCardFileWriter();
    private final RunCardDestinationChooser chooser = new SwingRunCardDestinationChooser();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "run-card");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * Prepares what every run's death screen shares.
     *
     * @param screens    the shared active-screen state the death screen is opened through
     * @param quit       the exit the death screen's Quit runs, the same one as the pause menu's
     * @param retry      the request the death screen's Retry makes
     * @param retryState the progress of a retry, shown on whichever death screen is up
     * @param wizard     the title screen's wizard, whose scale the fallen wizard matches
     */
    GameOverFeature(ScreenViewModel screens, QuitGameInputBoundary quit,
                    RetryRunInputBoundary retry, RetryRunViewModel retryState,
                    PlayerSprite wizard) {
        this.screens = screens;
        this.quit = quit;
        this.retry = retry;
        this.retryState = retryState;
        this.scene = new GameOverScene(wizard);
        // Never follows redirects, so every request stays on the address the service gave.
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(RUN_CARD_CONNECT_SECONDS))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        RenderJobLimits limits = new RenderJobLimits(
                Duration.ofSeconds(RUN_CARD_REQUEST_SECONDS),
                Duration.ofSeconds(RUN_CARD_DEADLINE_SECONDS),
                Duration.ofMillis(RUN_CARD_POLL_MILLIS), RUN_CARD_MAX_POLLS);
        renderer = new DevMiniToolsRunCardRenderer(http,
                URI.create(DevMiniToolsRunCardRenderer.ENDPOINT), limits);
    }

    /**
     * Builds the End a Run use case for one run. Its controller belongs in that run's game loop.
     *
     * @param run     the run's data
     * @param results where the run's final results are shown; shared with its death screen
     * @return the controller to tick once per game-loop tick
     */
    EndRunController createEndRun(InMemoryRunDataAccessObject run, RunResultsViewModel results) {
        return new EndRunController(new EndRunInteractor(run,
                new EndRunPresenter(results, screens)));
    }

    /**
     * Builds one run's death screen and the Save Run Card use case behind it.
     *
     * @param run     the run's data, whose results go on the card
     * @param results the run's final results to show; shared with its End a Run use case
     * @param arena   the run's game panel, captured for the card's background
     * @return the death screen, to show over that run's arena
     */
    GameOverPanel createPanel(InMemoryRunDataAccessObject run, RunResultsViewModel results,
                              GamePanel arena) {
        RunCardViewModel card = new RunCardViewModel();
        SaveRunCardInteractor saveRunCard = new SaveRunCardInteractor(run, renderer, writer,
                new SaveRunCardPresenter(card));
        return new GameOverPanel(scene, new GameOverController(saveRunCard, retry, quit),
                results, card, retryState, chooser,
                new ArenaSnapshot(arena, ArenaSnapshot.FALLBACK_RESOURCE), worker);
    }

    /** Stops the worker once its current save, if any, finishes. Call after the window closes. */
    void close() {
        worker.shutdown();
    }
}
