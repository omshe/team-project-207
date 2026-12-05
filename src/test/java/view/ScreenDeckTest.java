package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Checks that the deck shows the active screen and closes its window on request. */
class ScreenDeckTest {
    @Test
    void replacementArenaRemovesTheOldCard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
            ScreenDeck deck = new ScreenDeck(screens);
            JPanel original = new JPanel();
            JPanel replacement = new JPanel();
            deck.addScreen(Screen.GAME, original);

            deck.addScreen(Screen.GAME, replacement);

            assertEquals(null, original.getParent());
            assertTrue(replacement.isVisible());
            assertEquals(1, replacement.getParent().getComponentCount());
        });
    }

    @Test
    void showsTheActiveScreenAndFollowsChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
            JPanel game = new JPanel();
            JPanel menu = new JPanel();
            ScreenDeck deck = new ScreenDeck(screens);
            // Registered out of order: the active screen still ends up showing.
            deck.addScreen(Screen.GAME, game);
            deck.addScreen(Screen.MAIN_MENU, menu);

            assertTrue(menu.isVisible());
            assertFalse(game.isVisible());

            screens.setActiveScreen(Screen.GAME);

            assertTrue(game.isVisible());
            assertFalse(menu.isVisible());
        });
    }

    @Test
    void showsAnOverlayOnTopOfItsBaseScreen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
            JPanel menu = new JPanel();
            JPanel game = new JPanel();
            JPanel pause = new JPanel();
            ScreenDeck deck = new ScreenDeck(screens);
            deck.addScreen(Screen.MAIN_MENU, menu);
            deck.addScreen(Screen.GAME, game);
            deck.addOverlay(Screen.PAUSED, Screen.GAME, pause);
            assertFalse(pause.isVisible());

            screens.setActiveScreen(Screen.PAUSED);

            assertTrue(pause.isVisible());
            assertTrue(game.isVisible());
            assertFalse(menu.isVisible());

            screens.setActiveScreen(Screen.GAME);

            assertFalse(pause.isVisible());
            assertTrue(game.isVisible());
        });
    }

    @Test
    void sizesEveryLayerToTheDeck() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
            JPanel game = new JPanel();
            game.setPreferredSize(new Dimension(320, 200));
            JPanel pause = new JPanel();
            ScreenDeck deck = new ScreenDeck(screens);
            deck.addScreen(Screen.GAME, game);
            deck.addOverlay(Screen.PAUSED, Screen.GAME, pause);

            deck.setSize(deck.getPreferredSize());
            deck.doLayout();

            assertEquals(new Dimension(320, 200), deck.getPreferredSize());
            assertEquals(new Dimension(320, 200), pause.getSize());
        });
    }

    @Test
    void keepsTheCurrentScreenWhenTheActiveOneWasNeverRegistered() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
            JPanel menu = new JPanel();
            ScreenDeck deck = new ScreenDeck(screens);
            deck.addScreen(Screen.MAIN_MENU, menu);

            screens.setActiveScreen(Screen.GAME);

            assertTrue(menu.isVisible());
        });
    }

    @Test
    void ignoresCloseRequestsOutsideWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
            ScreenDeck deck = new ScreenDeck(screens);
            deck.addScreen(Screen.MAIN_MENU, new JPanel());

            screens.requestClose();

            assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        });
    }

    @Test
    void disposesApprovedClosureWithoutRepeatingTheCloseRequest() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display for a JFrame");
        SwingUtilities.invokeAndWait(() -> {
            ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
            ScreenDeck deck = new ScreenDeck(screens);
            JFrame frame = new JFrame();
            AtomicInteger closings = new AtomicInteger();
            try {
                frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
                frame.add(deck);
                frame.pack();
                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent event) {
                        closings.incrementAndGet();
                    }
                });

                screens.requestClose();

                assertEquals(0, closings.get());
                assertFalse(frame.isDisplayable());
            } finally {
                frame.dispose();
            }
        });
    }
}
