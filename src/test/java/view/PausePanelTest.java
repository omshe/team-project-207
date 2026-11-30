package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.pause.PauseMenuController;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the pause menu's buttons, Escape key and dimming on Swing's thread. */
class PausePanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;

    private final List<String> calls = new ArrayList<>();

    @Test
    void resumeButtonResumesTheRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(panel(), PausePanel.RESUME_LABEL).doClick();

            assertEquals(List.of("resume"), calls);
        });
    }

    @Test
    void quitButtonQuitsTheGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            button(panel(), PausePanel.QUIT_LABEL).doClick();

            assertEquals(List.of("quit"), calls);
        });
    }

    @Test
    void escapeResumesTheRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            Object action = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));

            panel.getActionMap().get(action)
                    .actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, ""));

            assertEquals(List.of("resume"), calls);
        });
    }

    @Test
    void dimsTheArenaAndShowsTheTitle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            panel.setSize(WIDTH, HEIGHT);
            panel.doLayout();
            BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            try {
                // Stand-in for the arena: plain white underneath the overlay.
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, WIDTH, HEIGHT);
                panel.paint(g2);
            } finally {
                g2.dispose();
            }

            int corner = image.getRGB(2, 2);
            assertNotEquals(Color.WHITE.getRGB(), corner, "the arena is dimmed");
            assertNotEquals(new Color(PausePanel.DIM.getRGB(), false).getRGB(), corner,
                    "the arena still shows through");
            assertTrue(contains(image, MenuButton.GOLD.getRGB()), "gold Paused title");
        });
    }

    private PausePanel panel() {
        return new PausePanel(new PauseMenuController(
                () -> calls.add("pause"), () -> calls.add("resume"), () -> calls.add("quit")));
    }

    private static JButton button(PausePanel panel, String label) {
        for (Component child : panel.getComponents()) {
            if (child instanceof JButton && label.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
        }
        throw new AssertionError("No button labelled " + label);
    }

    private static boolean contains(BufferedImage image, int rgb) {
        for (int y = 0; y < HEIGHT / 2; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (image.getRGB(x, y) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }
}
