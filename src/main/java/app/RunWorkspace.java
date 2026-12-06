package app;

import entity.RunProgress;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;
import use_case.load_run.LoadRunException;
import use_case.load_run.RunRestorationInterface;
import use_case.retry_run.RetryRunSessionInterface;
import use_case.shared.RunActivationInterface;
import use_case.shared.RunFreezeInterface;
import use_case.shared.RunSessionException;
import use_case.start_run.NewRunPreparationInterface;
import view.GameOverPanel;
import view.ScreenDeck;

/**
 * Prepares and installs run surfaces while keeping Swing work on the event thread. After a run
 * ends, Retry retires it and installs a fresh one in its place.
 */
final class RunWorkspace implements NewRunPreparationInterface, RunRestorationInterface,
        RunActivationInterface, RunFreezeInterface, RetryRunSessionInterface {
    private final Supplier<RunConfiguration> fresh;
    private final RunRestoration restoration;
    private final Function<RunConfiguration, RunSurface> surfaces;
    private final ScreenDeck deck;
    private RunSurface prepared;
    private volatile RunSurface active;
    private Optional<RunProgress> snapshot = Optional.empty();
    /** A retried run's death screen, registered once its arena shows (Swing's thread only). */
    private GameOverPanel pendingGameOver;

    RunWorkspace(Supplier<RunConfiguration> fresh, RunRestoration restoration,
                 Function<RunConfiguration, RunSurface> surfaces,
                 ScreenDeck deck, ScreenViewModel screens) {
        this.fresh = fresh;
        this.restoration = restoration;
        this.surfaces = surfaces;
        this.deck = deck;
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN, event -> {
            if (active != null) {
                if (screens.getActiveScreen() == Screen.GAME) {
                    active.resume();
                    SwingUtilities.invokeLater(() -> registerPendingGameOver());
                } else {
                    active.pause();
                }
            }
        });
    }

    @Override
    public void prepareNewRun() throws RunSessionException {
        try {
            prepareSurface(fresh.get());
        } catch (IllegalArgumentException | IllegalStateException error) {
            throw new RunSessionException("The new run could not be prepared.", error);
        }
    }

    @Override
    public void prepareFreshRun() throws RunSessionException {
        prepareNewRun();
    }

    @Override
    public boolean hasEndedRun() throws RunSessionException {
        boolean[] ended = new boolean[1];
        onUi(() -> ended[0] = active != null && active.isOver());
        return ended[0];
    }

    /**
     * Swaps the ended run's arena for the prepared one and releases the ended run. The ended
     * run's death screen stays registered (and showing) until the presenter makes the arena
     * active; only then does the fresh run's death screen take its place, so the fresh run's
     * empty results never flash on screen.
     */
    @Override
    public void replaceEndedRun() throws RunSessionException {
        onUi(() -> {
            if (prepared == null || active == null || !active.isOver()) {
                throw new IllegalStateException("No ended run can be replaced.");
            }
            final RunSurface ended = active;
            deck.addScreen(Screen.GAME, prepared.getPanel());
            pendingGameOver = prepared.getGameOverPanel();
            active = prepared;
            prepared = null;
            ended.close();
        });
    }

    @Override
    public void prepare(RunProgress progress) throws LoadRunException {
        restoration.prepare(progress);
        try {
            prepareSurface(restoration.getPreparedRun().orElseThrow());
        } catch (RunSessionException error) {
            throw new LoadRunException("The saved run could not be displayed.", error);
        }
    }

    @Override
    public boolean hasActiveRun() {
        return active != null;
    }

    @Override
    public void activate() throws RunSessionException {
        onUi(() -> {
            if (prepared == null || active != null) {
                throw new IllegalStateException("No replacement session can be activated.");
            }
            deck.addScreen(Screen.GAME, prepared.getPanel());
            deck.addOverlay(Screen.GAME_OVER, Screen.GAME, prepared.getGameOverPanel());
            active = prepared;
            prepared = null;
        });
    }

    @Override
    public Optional<RunProgress> freeze() throws RunSessionException {
        onUi(() -> {
            snapshot = Optional.empty();
            if (active != null) {
                snapshot = active.freeze();
            }
        });
        return snapshot;
    }

    /** Releases active and staged resources after the window actually closes, on Swing. */
    void close() {
        if (active != null) {
            active.close();
        }
        if (prepared != null) {
            prepared.close();
            prepared = null;
        }
    }

    private void registerPendingGameOver() {
        if (pendingGameOver != null) {
            deck.addOverlay(Screen.GAME_OVER, Screen.GAME, pendingGameOver);
            pendingGameOver = null;
        }
    }

    private void prepareSurface(RunConfiguration run) throws RunSessionException {
        onUi(() -> {
            if (prepared != null) {
                prepared.close();
                prepared = null;
            }
            prepared = surfaces.apply(run);
        });
    }

    private static void onUi(Runnable action) throws RunSessionException {
        FutureTask<Void> task = new FutureTask<>(action, null);
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    task.get();
                    return;
                } catch (InterruptedException error) {
                    // Observe the queued operation's actual outcome before releasing its caller.
                    interrupted = true;
                }
            }
        } catch (ExecutionException error) {
            throw new RunSessionException("The session could not be updated.", error.getCause());
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
