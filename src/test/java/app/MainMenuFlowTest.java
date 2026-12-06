package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.main_menu.MainMenuController;
import interface_adapter.main_menu.QuitGamePresenter;
import interface_adapter.main_menu.StartRunPresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.tutorial.CloseTutorialPresenter;
import interface_adapter.tutorial.OpenTutorialPresenter;
import interface_adapter.tutorial.TutorialController;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.quit_game.QuitGameInteractor;
import use_case.read_tutorial.CloseTutorialInteractor;
import use_case.read_tutorial.OpenTutorialInteractor;
import use_case.start_run.StartRunInteractor;
import view.ScreenDeck;

/** Runs the menu choices through the real use cases, presenters and screen deck. */
class MainMenuFlowTest {
    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final MainMenuController controller = new MainMenuController(
            new StartRunInteractor(new StartRunPresenter(screens)),
            new QuitGameInteractor(new QuitGamePresenter(screens)),
            new OpenTutorialInteractor(new OpenTutorialPresenter(screens)));
    private final TutorialController tutorialController = new TutorialController(
            new CloseTutorialInteractor(new CloseTutorialPresenter(screens)));
    private final JPanel menu = new JPanel();
    private final JPanel tutorial = new JPanel();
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

    @Test
    void tutorialReplacesTheMenuAndBackReturnsToIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            deck();

            controller.tutorial();
            assertEquals(Screen.TUTORIAL, screens.getActiveScreen());
            assertTrue(tutorial.isVisible());
            assertFalse(menu.isVisible());

            tutorialController.back();
            assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
            assertTrue(menu.isVisible());
            assertFalse(tutorial.isVisible());
            assertFalse(game.isVisible(), "reading the tutorial starts no run");
            assertEquals(0, closeRequests.get());
        });
    }

    private void deck() {
        ScreenDeck deck = new ScreenDeck(screens);
        deck.addScreen(Screen.MAIN_MENU, menu);
        deck.addScreen(Screen.TUTORIAL, tutorial);
        deck.addScreen(Screen.GAME, game);
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closeRequests.incrementAndGet());
    }
}
