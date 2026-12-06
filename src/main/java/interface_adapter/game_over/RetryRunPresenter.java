package interface_adapter.game_over;

import interface_adapter.run.RunMenuViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.Executor;
import use_case.retry_run.RetryRunOutputBoundary;

/**
 * Shows the progress and outcome of Retry on the death screen, and opens the fresh run's arena
 * once it is ready. Every update runs on the user interface's executor, in order.
 */
public final class RetryRunPresenter implements RetryRunOutputBoundary {
    /** Status line while the fresh run is being prepared. */
    public static final String WORKING_MESSAGE = "Preparing a fresh run...";
    /** Start of the status line after a failed retry; the reason follows. */
    public static final String FAIL_PREFIX = "Could not start a fresh run: ";

    private final RetryRunViewModel retry;
    private final RunMenuViewModel persistence;
    private final ScreenViewModel screens;
    private final Executor ui;

    /**
     * Creates the presenter.
     *
     * @param retry       where the death screen's retry status is stored; must not be null
     * @param persistence where an old-save cleanup error is shown; cleared once the fresh run
     *                    starts, since retrying removed that save; must not be null
     * @param screens     where the active screen is stored; must not be null
     * @param ui          ordered executor for the user interface's thread; must not be null
     */
    public RetryRunPresenter(RetryRunViewModel retry, RunMenuViewModel persistence,
                             ScreenViewModel screens, Executor ui) {
        this.retry = retry;
        this.persistence = persistence;
        this.screens = screens;
        this.ui = ui;
    }

    @Override
    public void prepareWorkingView() {
        ui.execute(() -> retry.setState(new RetryRunState(true, WORKING_MESSAGE, false)));
    }

    @Override
    public void prepareSuccessView() {
        ui.execute(() -> {
            retry.setState(RetryRunState.IDLE);
            persistence.setCleanupMessage("");
            screens.setActiveScreen(Screen.GAME);
        });
    }

    @Override
    public void prepareFailView(String message) {
        ui.execute(() -> retry.setState(new RetryRunState(false, FAIL_PREFIX + message, true)));
    }
}
