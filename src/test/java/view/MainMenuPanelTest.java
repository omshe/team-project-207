package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.main_menu.MainMenuController;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the title menu's choices, layout, keys, status line and drawing on Swing's thread. */
class MainMenuPanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int WIZARD_SCALE = 6;
    private static final int LARGER = 200;
    private static final int SMALL_WIZARD_SCALE = 3;

    private final List<String> choices = new ArrayList<>();

    @Test
    void newRunChoiceStartsRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(menu(), MainMenuPanel.PLAY_LABEL).doClick();

            assertEquals(List.of("play"), choices);
        });
    }

    @Test
    void tutorialChoiceOpensTheTutorial() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(menu(), MainMenuPanel.TUTORIAL_LABEL).doClick();

            assertEquals(List.of("tutorial"), choices);
        });
    }

    @Test
    void exitChoiceQuitsTheGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(menu(), MainMenuPanel.EXIT_LABEL).doClick();

            assertEquals(List.of("exit"), choices);
        });
    }

    @Test
    void stacksCentredChoicesUnderTheTitleWithNewRunFirst() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = laidOut(menu());

            JButton play = button(menu, MainMenuPanel.PLAY_LABEL);
            JButton tutorial = button(menu, MainMenuPanel.TUTORIAL_LABEL);
            JButton exit = button(menu, MainMenuPanel.EXIT_LABEL);
            assertTrue(play.getY() > HEIGHT / 3, "choices sit below the title");
            assertTrue(tutorial.getY() >= play.getY() + play.getHeight());
            assertTrue(exit.getY() >= tutorial.getY() + tutorial.getHeight());
            assertEquals(WIDTH / 2, play.getX() + play.getWidth() / 2, 1);
            assertEquals(WIDTH / 2, exit.getX() + exit.getWidth() / 2, 1);
        });
    }

    @Test
    void addsNewChoicesBetweenNewRunAndTutorial() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            TitleMenuItem added = menu.addChoice("Continue", () -> choices.add("continue"));
            laidOut(menu);

            JButton play = button(menu, MainMenuPanel.PLAY_LABEL);
            JButton tutorial = button(menu, MainMenuPanel.TUTORIAL_LABEL);
            assertTrue(added.getY() > play.getY());
            assertTrue(added.getY() < tutorial.getY());
            added.doClick();
            assertEquals(List.of("continue"), choices);
        });
    }

    @Test
    void hiddenChoicesLeaveNoGap() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = laidOut(menu());
            int exitY = button(menu, MainMenuPanel.EXIT_LABEL).getY();
            TitleMenuItem hidden = menu.addChoice("Hidden", () -> choices.add("hidden"));
            hidden.setVisible(false);
            laidOut(menu);

            assertEquals(exitY, button(menu, MainMenuPanel.EXIT_LABEL).getY());
        });
    }

    @Test
    void highlightsNewRunFirstAndArrowKeysSkipChoicesThatCannotBePicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            TitleMenuItem unavailable = menu.addChoice("Continue", () -> {});
            unavailable.setEnabled(false);
            TitleMenuItem play = item(menu, MainMenuPanel.PLAY_LABEL);
            TitleMenuItem tutorial = item(menu, MainMenuPanel.TUTORIAL_LABEL);
            assertTrue(play.isHighlighted());

            press(menu, MenuSelection.DOWN);
            assertTrue(tutorial.isHighlighted(), "the disabled choice is skipped");
            assertFalse(play.isHighlighted());

            press(menu, MenuSelection.DOWN);
            TitleMenuItem exit = item(menu, MainMenuPanel.EXIT_LABEL);
            assertTrue(exit.isHighlighted());

            press(menu, MenuSelection.DOWN);
            assertTrue(play.isHighlighted(), "the highlight wraps to the top");

            press(menu, MenuSelection.UP);
            assertTrue(exit.isHighlighted(), "and wraps back to the bottom");
        });
    }

    @Test
    void disablingTheActionsFadesNewRunTutorialAndExit() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            menu.setActionsEnabled(false);

            assertFalse(button(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
            assertFalse(button(menu, MainMenuPanel.TUTORIAL_LABEL).isEnabled());
            assertFalse(button(menu, MainMenuPanel.EXIT_LABEL).isEnabled());
            assertEquals(TitleMenuItem.UNAVAILABLE,
                    item(menu, MainMenuPanel.PLAY_LABEL).labelColor());

            menu.setActionsEnabled(true);
            assertTrue(button(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
            assertEquals(TitleMenuItem.HIGHLIGHT,
                    item(menu, MainMenuPanel.PLAY_LABEL).labelColor(),
                    "the highlight returns to New Run");
        });
    }

    @Test
    void keepsTheStatusLine() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            assertEquals("", menu.getStatus());

            menu.setStatus("Preparing new run...", false);

            assertEquals("Preparing new run...", menu.getStatus());
        });
    }

    @Test
    void acceptsOnlyOnePromptAndPutsItOnTop() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            MenuPrompt prompt = menu.addPrompt("Yes", () -> {}, "No", () -> {});

            assertSame(prompt, menu.getComponent(0));
            assertFalse(prompt.isVisible());
            assertThrows(IllegalStateException.class,
                    () -> menu.addPrompt("Yes", () -> {}, "No", () -> {}));
        });
    }

    @Test
    void drawsTheGoldTitleAtTheTop() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = paint(menu(), WIDTH, HEIGHT);

            assertTrue(contains(image, 0, 0, WIDTH, HEIGHT / 3,
                    MainMenuPanel.TITLE_COLOR.getRGB()), "title gold near the top");
        });
    }

    @Test
    void drawsTheWizardOnTheLeftOnly() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage large = paint(menu(PlayerSprite.wizard(WIZARD_SCALE)), WIDTH, HEIGHT);
            BufferedImage small = paint(menu(PlayerSprite.wizard(SMALL_WIZARD_SCALE)), WIDTH,
                    HEIGHT);

            assertTrue(differs(large, small, 0, HEIGHT / 2, WIDTH / 3, HEIGHT),
                    "the wizard's size shows on the left");
            assertFalse(differs(large, small, WIDTH * 2 / 3, HEIGHT / 2, WIDTH, HEIGHT),
                    "nothing on the right depends on the wizard");
        });
    }

    @Test
    void centresTheSceneWhenThePanelIsLarger() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = paint(menu(), WIDTH + LARGER, HEIGHT + LARGER);

            assertEquals(MainMenuPanel.BACKGROUND.getRGB(), image.getRGB(2, 2));
            assertTrue(contains(image, LARGER / 2, LARGER / 2, LARGER / 2 + WIDTH,
                    LARGER / 2 + HEIGHT / 3, MainMenuPanel.TITLE_COLOR.getRGB()));
        });
    }

    private MainMenuPanel menu() {
        return menu(PlayerSprite.wizard(WIZARD_SCALE));
    }

    private MainMenuPanel menu(PlayerSprite wizard) {
        MainMenuController controller = new MainMenuController(
                () -> choices.add("play"), () -> choices.add("exit"),
                () -> choices.add("tutorial"));
        return new MainMenuPanel(controller, wizard, WIDTH, HEIGHT);
    }

    private static MainMenuPanel laidOut(MainMenuPanel menu) {
        menu.setSize(WIDTH, HEIGHT);
        menu.doLayout();
        return menu;
    }

    private static void press(MainMenuPanel menu, String key) {
        menu.getActionMap().get(key).actionPerformed(new ActionEvent(menu, 0, key));
    }

    private static JButton button(MainMenuPanel menu, String label) {
        return item(menu, label);
    }

    private static TitleMenuItem item(MainMenuPanel menu, String label) {
        for (Component child : menu.getComponents()) {
            if (child instanceof TitleMenuItem && label.equals(((TitleMenuItem) child).getText())) {
                return (TitleMenuItem) child;
            }
        }
        throw new AssertionError("No choice labelled " + label);
    }

    private static BufferedImage paint(MainMenuPanel menu, int width, int height) {
        menu.setSize(width, height);
        menu.doLayout();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            menu.paint(g2);
        } finally {
            g2.dispose();
        }
        return image;
    }

    private static boolean differs(BufferedImage first, BufferedImage second, int left,
                                   int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (first.getRGB(x, y) != second.getRGB(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean contains(BufferedImage image, int left, int top, int right,
                                    int bottom, int rgb) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (image.getRGB(x, y) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }
}
