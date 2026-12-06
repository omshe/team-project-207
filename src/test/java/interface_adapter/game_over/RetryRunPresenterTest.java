package interface_adapter.game_over;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.run.RunMenuViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.beans.PropertyChangeListener;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Test;

/** Checks what the death screen and the window show at each step of a retry. */
class RetryRunPresenterTest {
    private final RetryRunViewModel retry = new RetryRunViewModel();
    private final RunMenuViewModel persistence = new RunMenuViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME_OVER);
    private final Queue<Runnable> pending = new ArrayDeque<>();
    private final Executor ui = command -> pending.add(command);
    private final RetryRunPresenter presenter =
            new RetryRunPresenter(retry, persistence, screens, ui);

    @Test
    void workingKeepsTheDeathScreenUpAndMakesItsChoicesWait() {
        presenter.prepareWorkingView();
        assertSame(RetryRunState.IDLE, retry.getState(), "nothing changes off the UI thread");

        pending.remove().run();

        assertTrue(retry.getState().isWorking());
        assertEquals(RetryRunPresenter.WORKING_MESSAGE, retry.getState().getMessage());
        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
    }

    @Test
    void successOpensTheFreshArenaAndClearsOldNews() {
        persistence.setCleanupMessage("Old save not cleared: disk busy");
        presenter.prepareWorkingView();
        presenter.prepareSuccessView();

        pending.remove().run();
        pending.remove().run();

        assertSame(RetryRunState.IDLE, retry.getState());
        assertEquals("", persistence.getCleanupMessage(), "the retry removed that save");
        assertEquals(Screen.GAME, screens.getActiveScreen());
    }

    @Test
    void failureExplainsWhyAndStaysOnTheDeathScreen() {
        presenter.prepareWorkingView();
        presenter.prepareFailView("The old save could not be removed.");

        pending.remove().run();
        pending.remove().run();

        RetryRunState state = retry.getState();
        assertFalse(state.isWorking(), "the player can try again or quit");
        assertTrue(state.isError());
        assertEquals(RetryRunPresenter.FAIL_PREFIX + "The old save could not be removed.",
                state.getMessage());
        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
    }

    @Test
    void listenersCanStopFollowingTheSharedState() {
        int[] heard = new int[1];
        PropertyChangeListener listener = event -> heard[0]++;
        retry.addPropertyChangeListener(listener);
        retry.setState(RetryRunState.IDLE);
        retry.removePropertyChangeListener(listener);
        retry.setState(RetryRunState.IDLE);

        assertEquals(1, heard[0]);
    }
}
