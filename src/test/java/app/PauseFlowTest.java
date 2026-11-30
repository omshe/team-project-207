package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.main_menu.QuitGamePresenter;
import interface_adapter.pause.PauseGamePresenter;
import interface_adapter.pause.PauseMenuController;
import interface_adapter.pause.ResumeGamePresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.pause_game.PauseGameInteractor;
import use_case.quit_game.QuitGameInteractor;
import use_case.resume_game.ResumeGameInteractor;
import view.ScreenDeck;

/** Runs pause, resume and quit through the real use cases, presenters and screen deck. */
class PauseFlowTest {
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
    private final PauseMenuController controller = new PauseMenuController(
            new PauseGameInteractor(new PauseGamePresenter(screens)),
            new ResumeGameInteractor(new ResumeGamePresenter(screens)),
            new QuitGameInteractor(new QuitGamePresenter(screens)));
    private final JPanel game = new JPanel();
    private final JPanel pause = new JPanel();
    private final AtomicInteger closeRequests = new AtomicInteger();

    @Test
    void pauseShowsThePauseMenuOverTheArena() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();

            controller.pause();

            assertTrue(pause.isVisible());
            assertTrue(game.isVisible());
        });
    }

    @Test
    void resumeHidesThePauseMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();
            controller.pause();

            controller.resume();

            assertEquals(Screen.GAME, screens.getActiveScreen());
            assertFalse(pause.isVisible());
            assertTrue(game.isVisible());
        });
    }

    @Test
    void quitFromThePauseMenuClosesTheGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();
            controller.pause();

            controller.quit();

            assertEquals(1, closeRequests.get());
        });
    }

    private void deck() {
        ScreenDeck deck = new ScreenDeck(screens);
        deck.addScreen(Screen.GAME, game);
        deck.addOverlay(Screen.PAUSED, Screen.GAME, pause);
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closeRequests.incrementAndGet());
    }
}
