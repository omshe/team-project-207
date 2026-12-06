package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.tutorial.TutorialController;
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

/** Checks the tutorial screen's Back choice, keys, layout and drawing on Swing's thread. */
class TutorialPanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int LARGER = 200;

    private final List<String> calls = new ArrayList<>();

    @Test
    void backChoiceReturnsToTheMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            back(panel()).doClick();

            assertEquals(List.of("back"), calls);
        });
    }

    @Test
    void escapeReturnsToTheMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TutorialPanel panel = panel();
            Object action = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));

            panel.getActionMap().get(action)
                    .actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, ""));

            assertEquals(List.of("back"), calls);
        });
    }

    @Test
    void spaceNeverPicksBackButEnterDoes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TitleMenuItem back = back(panel());

            assertNull(actionFor(back, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0)),
                    "trying out Space to block must not leave the tutorial");
            assertNull(actionFor(back, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, true)));
            assertNotNull(actionFor(back, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)));
        });
    }

    @Test
    void backIsHighlightedAndCentredAtTheBottom() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TutorialPanel panel = panel();
            panel.setSize(WIDTH, HEIGHT);
            panel.doLayout();
            TitleMenuItem back = back(panel);

            assertTrue(back.isHighlighted());
            assertEquals(WIDTH / 2, back.getX() + back.getWidth() / 2, 1);
            assertTrue(back.getY() > HEIGHT * 3 / 4, "Back sits under both steps");
            assertTrue(back.getY() + back.getHeight() <= HEIGHT, "Back fits on screen");
        });
    }

    @Test
    void drawsTheGoldHeadingAtTheTop() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = paint(panel(), WIDTH, HEIGHT);

            assertTrue(contains(image, 0, 0, WIDTH, HEIGHT / 8, TitleLettering.GOLD.getRGB()),
                    "the heading is lettered in the title's gold");
        });
    }

    @Test
    void centresTheSceneWhenThePanelIsLarger() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TutorialPanel panel = panel();
            BufferedImage image = paint(panel, WIDTH + LARGER, HEIGHT + LARGER);

            assertEquals(MainMenuPanel.BACKGROUND.getRGB(), image.getRGB(2, 2));
            assertTrue(contains(image, LARGER / 2, LARGER / 2, LARGER / 2 + WIDTH,
                    LARGER / 2 + HEIGHT / 8, TitleLettering.GOLD.getRGB()));
            assertEquals(WIDTH / 2 + LARGER / 2,
                    back(panel).getX() + back(panel).getWidth() / 2, 1);
        });
    }

    private TutorialPanel panel() {
        return new TutorialPanel(new TutorialController(() -> calls.add("back")), WIDTH,
                HEIGHT);
    }

    private static TitleMenuItem back(TutorialPanel panel) {
        for (Component child : panel.getComponents()) {
            if (child instanceof TitleMenuItem
                    && TutorialPanel.BACK_LABEL.equals(((TitleMenuItem) child).getText())) {
                return (TitleMenuItem) child;
            }
        }
        throw new AssertionError("No Back choice");
    }

    private static Object actionFor(JComponent component, KeyStroke key) {
        Object name = component.getInputMap(JComponent.WHEN_FOCUSED).get(key);
        if (name == null) {
            return null;
        }
        return component.getActionMap().get(name);
    }

    private static BufferedImage paint(TutorialPanel panel, int width, int height) {
        panel.setSize(width, height);
        panel.doLayout();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            panel.paint(g2);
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
}
