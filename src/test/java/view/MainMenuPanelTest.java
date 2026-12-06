package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.main_menu.MainMenuController;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the menu's buttons, title and wizard on Swing's thread. */
class MainMenuPanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int WIZARD_SCALE = 6;

    private final List<String> choices = new ArrayList<>();

    @Test
    void playButtonStartsRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(menu(), MainMenuPanel.PLAY_LABEL).doClick();

            assertEquals(List.of("play"), choices);
        });
    }

    @Test
    void exitButtonQuitsTheGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(menu(), MainMenuPanel.EXIT_LABEL).doClick();

            assertEquals(List.of("exit"), choices);
        });
    }

    @Test
    void stacksPlayAboveExitBelowTheMiddle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            menu.setSize(WIDTH, HEIGHT);
            menu.doLayout();

            JButton play = button(menu, MainMenuPanel.PLAY_LABEL);
            JButton exit = button(menu, MainMenuPanel.EXIT_LABEL);
            assertTrue(play.getY() > HEIGHT / 2);
            assertTrue(exit.getY() > play.getY() + play.getHeight());
            assertEquals(WIDTH / 2, play.getX() + play.getWidth() / 2);
            assertEquals(WIDTH / 2, exit.getX() + exit.getWidth() / 2);
        });
    }

    @Test
    void drawsTheTitleAtTheTopAndTheWizardInTheMiddle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = paint(menu());

            assertTrue(contains(image, 0, 0, WIDTH, HEIGHT / 4,
                    MainMenuPanel.TITLE_COLOR.getRGB()), "title colour near the top");
            assertTrue(hasForeground(image, WIDTH / 2 - 60, HEIGHT / 3, WIDTH / 2 + 60,
                    HEIGHT * 3 / 5), "wizard pixels in the middle");
            assertEquals(MainMenuPanel.BACKGROUND.getRGB(), image.getRGB(5, HEIGHT / 2));
        });
    }

    private MainMenuPanel menu() {
        MainMenuController controller = new MainMenuController(
                () -> choices.add("play"), () -> choices.add("exit"));
        return new MainMenuPanel(controller, PlayerSprite.wizard(WIZARD_SCALE), WIDTH, HEIGHT);
    }

    private static JButton button(MainMenuPanel menu, String label) {
        for (Component child : menu.getComponents()) {
            if (child instanceof JButton && label.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
        }
        throw new AssertionError("No button labelled " + label);
    }

    private static BufferedImage paint(MainMenuPanel menu) {
        menu.setSize(WIDTH, HEIGHT);
        menu.doLayout();
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            menu.paint(g2);
        } finally {
            g2.dispose();
        }
        return image;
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

    private static boolean hasForeground(BufferedImage image, int left, int top, int right,
                                         int bottom) {
        int background = MainMenuPanel.BACKGROUND.getRGB();
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (image.getRGB(x, y) != background) {
                    return true;
                }
            }
        }
        return false;
    }
}
