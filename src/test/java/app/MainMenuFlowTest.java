package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.main_menu.MainMenuController;
import interface_adapter.main_menu.QuitGamePresenter;
import interface_adapter.main_menu.StartRunPresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.quit_game.QuitGameInteractor;
import use_case.start_run.StartRunInteractor;
import view.ScreenDeck;

/** Runs the menu choices through the real use cases, presenters and screen deck. */
class MainMenuFlowTest {
    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final MainMenuController controller = new MainMenuController(
            new StartRunInteractor(new StartRunPresenter(screens)),
            new QuitGameInteractor(new QuitGamePresenter(screens)));
    private final JPanel menu = new JPanel();
    private final JPanel game = new JPanel();
    private final AtomicInteger closeRequests = new AtomicInteger();

    @Test
    void playReplacesTheMenuWithTheArena() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();

            controller.play();

            assertTrue(game.isVisible());
            assertFalse(menu.isVisible());
            assertEquals(0, closeRequests.get());
        });
    }

    @Test
    void exitClosesTheGameWithoutStartingRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();

            controller.exit();

            assertEquals(1, closeRequests.get());
            assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
            assertTrue(menu.isVisible());
            assertFalse(game.isVisible());
        });
    }

    private void deck() {
        ScreenDeck deck = new ScreenDeck(screens);
        deck.addScreen(Screen.MAIN_MENU, menu);
        deck.addScreen(Screen.GAME, game);
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closeRequests.incrementAndGet());
    }
}
