package interface_adapter.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.load_run.LoadRunOutputData;

/** Checks persistence feedback and navigation without real files or a Swing window. */
class RunPersistencePresenterTest {
    private static final int WAVE = 7;
    private static final long ELAPSED = 1000;
    private final RunMenuViewModel model = new RunMenuViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final LoadRunViewModel saved = new LoadRunViewModel();
    private final Queue<Runnable> pending = new ArrayDeque<>();
    private final Executor ui = command -> pending.add(command);
    private final AtomicInteger closes = new AtomicInteger();

    @Test
    void exitFailureKeepsTheFrozenScreenOpenAndSuccessAloneRequestsClose() {
        screens.setActiveScreen(Screen.GAME);
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closes.incrementAndGet());
        ExitRunPresenter presenter = new ExitRunPresenter(model, screens, ui);
        presenter.prepareWorkingView();
        assertEquals(Screen.GAME, screens.getActiveScreen());
        pending.remove().run();
        assertEquals(Screen.PERSISTENCE, screens.getActiveScreen());
        assertFalse(model.getState().isExitRetry());

        presenter.prepareFailView("disk full");
        pending.remove().run();
        assertEquals(0, closes.get());
        assertTrue(model.getState().isExitRetry());
        assertTrue(model.getState().getMessage().contains("disk full"));
        presenter.prepareSuccessView();
        pending.remove().run();
        assertEquals(1, closes.get());
    }

    @Test
    void replacementPromptAndFailureDoNotNavigateIntoGameplay() {
        NewRunPresenter presenter = new NewRunPresenter(model, screens, ui);
        presenter.prepareConfirmationView();
        pending.remove().run();
        assertTrue(model.getState().isConfirmation());
        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        presenter.prepareFailView("blocked");
        pending.remove().run();
        assertFalse(model.getState().isConfirmation());
        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        presenter.prepareSuccessView();
        pending.remove().run();
        assertEquals(Screen.GAME, screens.getActiveScreen());
    }

    @Test
    void availabilityDisplaysSavedValuesWithoutStartingGameplay() {
        RunLoadPresenter presenter = loadPresenter(false);
        presenter.prepareSuccessView(new LoadRunOutputData("saved", WAVE, 1, ELAPSED));
        pending.remove().run();

        assertTrue(saved.getState().isAvailable());
        assertEquals("0:00:01", saved.getState().getElapsedTime());
        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
    }

    @Test
    void failedContinueClearsPreviouslyAdvertisedAvailability() {
        RunLoadPresenter presenter = loadPresenter(true);
        new LoadRunPresenter(saved).prepareSuccessView(
                new LoadRunOutputData("saved", WAVE, 1, ELAPSED));
        presenter.prepareFailView("corrupt");
        pending.remove().run();

        assertFalse(saved.getState().isAvailable());
        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        assertTrue(saved.getState().getMessage().contains("corrupt"));
    }

    @Test
    void successfulActivationShowsArenaAndUnavailableRefreshCancelsPrompt() {
        RunLoadPresenter presenter = loadPresenter(true);
        presenter.prepareSuccessView(new LoadRunOutputData("saved", WAVE, 1, ELAPSED));
        pending.remove().run();
        assertEquals(Screen.GAME, screens.getActiveScreen());
        screens.setActiveScreen(Screen.MAIN_MENU);
        model.setState(new RunMenuState("replace?", true, false));
        loadPresenter(false).prepareUnavailableView();
        pending.remove().run();
        assertFalse(model.getState().isConfirmation());
        assertFalse(saved.getState().isAvailable());
    }

    @Test
    void cleanupFeedbackCannotDismissAnExitFailureOrReplaceTheDefeatScreen() {
        screens.setActiveScreen(Screen.PERSISTENCE);
        model.setState(new RunMenuState("exit failed", false, true));
        DefeatCleanupPresenter presenter = new DefeatCleanupPresenter(model, ui);
        presenter.prepareFailView("blocked");
        pending.remove().run();
        assertTrue(model.getCleanupMessage().contains("blocked"));
        presenter.prepareSuccessView();
        pending.remove().run();

        assertEquals("", model.getCleanupMessage());
        assertEquals(Screen.PERSISTENCE, screens.getActiveScreen());
        assertTrue(model.getState().isExitRetry());
    }

    private RunLoadPresenter loadPresenter(boolean showArena) {
        return new RunLoadPresenter(new LoadRunPresenter(saved), model, screens, ui, showArena);
    }
}
