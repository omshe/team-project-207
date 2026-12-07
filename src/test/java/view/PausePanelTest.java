package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the pause menu's choices, keys and dimming on Swing's thread. */
class PausePanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;

    private final List<String> calls = new ArrayList<>();

    @Test
    void resumeChoiceResumesTheRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            choice(panel(), PausePanel.RESUME_LABEL).doClick();

            assertEquals(List.of("resume"), calls);
        });
    }

    @Test
    void quitChoiceQuitsTheGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            choice(panel(), PausePanel.QUIT_LABEL).doClick();

            assertEquals(List.of("quit"), calls);
        });
    }

    @Test
    void escapeResumesTheRun() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            Object action = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));

            press(panel, action);

            assertEquals(List.of("resume"), calls);
        });
    }

    @Test
    void highlightsResumeFirstAndArrowKeysMoveTheHighlight() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            TitleMenuItem resume = choice(panel, PausePanel.RESUME_LABEL);
            TitleMenuItem quit = choice(panel, PausePanel.QUIT_LABEL);
            assertTrue(resume.isHighlighted());

            press(panel, MenuSelection.DOWN);

            assertTrue(quit.isHighlighted());
            assertFalse(resume.isHighlighted());
        });
    }

    @Test
    void reopeningHighlightsResumeAgain() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            press(panel, MenuSelection.DOWN);

            panel.requestFocusInWindow();

            assertTrue(choice(panel, PausePanel.RESUME_LABEL).isHighlighted(),
                    "Enter right after pausing must never quit");
            assertFalse(choice(panel, PausePanel.QUIT_LABEL).isHighlighted());
        });
    }

    @Test
    void spaceNeverPicksChoiceButEnterDoes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PausePanel panel = panel();
            for (String label : List.of(PausePanel.RESUME_LABEL, PausePanel.QUIT_LABEL)) {
                TitleMenuItem item = choice(panel, label);

                assertNull(actionFor(item, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0)),
                        "a Space still held for the shield must not pick " + label);
                assertNull(actionFor(item, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, true)));
                assertNotNull(actionFor(item, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)));
            }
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
            assertTrue(contains(image, TitleLettering.GOLD.getRGB()), "gold Paused title");
            assertTrue(contains(image, TitleMenuItem.HIGHLIGHT.getRGB()),
                    "the highlighted Resume is drawn in gold");
        });
    }

    private PausePanel panel() {
        return new PausePanel(new PauseMenuController(
                () -> calls.add("pause"), () -> calls.add("resume"), () -> calls.add("quit")));
    }

    private static void press(JComponent component, Object actionKey) {
        component.getActionMap().get(actionKey)
                .actionPerformed(new ActionEvent(component, ActionEvent.ACTION_PERFORMED, ""));
    }

    private static Object actionFor(JComponent component, KeyStroke key) {
        Object name = component.getInputMap(JComponent.WHEN_FOCUSED).get(key);
        if (name == null) {
            return null;
        }
        return component.getActionMap().get(name);
    }

    private static TitleMenuItem choice(PausePanel panel, String label) {
        for (Component child : panel.getComponents()) {
            if (child instanceof TitleMenuItem && label.equals(((TitleMenuItem) child).getText())) {
                return (TitleMenuItem) child;
            }
        }
        throw new AssertionError("No choice labelled " + label);
    }

    private static boolean contains(BufferedImage image, int rgb) {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (image.getRGB(x, y) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }
}
