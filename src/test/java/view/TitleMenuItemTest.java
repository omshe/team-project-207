package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks a title-menu choice's colours, detail line, size, keys and drawing. */
class TitleMenuItemTest {
    private static final float SIZE = 32f;

    private final MenuCursor cursor = new MenuCursor();

    @Test
    void labelColourFollowsHighlightAndAvailability() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TitleMenuItem item = new TitleMenuItem("New Run", SIZE, cursor);
            assertEquals(TitleMenuItem.LABEL, item.labelColor());

            item.setHighlighted(true);
            assertEquals(TitleMenuItem.HIGHLIGHT, item.labelColor());

            item.setEnabled(false);
            assertEquals(TitleMenuItem.UNAVAILABLE, item.labelColor(),
                    "a disabled choice never shows its highlight");
        });
    }

    @Test
    void detailLineAddsHeightAndCanWarn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TitleMenuItem item = new TitleMenuItem("Continue", SIZE, cursor);
            Dimension plain = item.getPreferredSize();

            item.setDetail("Wave 4 · 7 HP · 0:03:12", false);
            Dimension detailed = item.getPreferredSize();
            assertTrue(detailed.height > plain.height);
            assertEquals("Wave 4 · 7 HP · 0:03:12", item.getDetail());
            assertFalse(item.isWarning());

            item.setDetail("Unable to load progress: the file is damaged and cannot be read "
                    + "by this version of the game.", true);
            assertTrue(item.getPreferredSize().height > detailed.height, "long details wrap");
            assertTrue(item.isWarning());

            item.setDetail("", false);
            assertEquals(plain, item.getPreferredSize());
        });
    }

    @Test
    void enterPicksTheChoiceWhileFocused() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TitleMenuItem item = new TitleMenuItem("Exit", SIZE, cursor);
            List<String> picked = new ArrayList<>();
            item.addActionListener(event -> picked.add(item.getText()));

            Object key = item.getInputMap(JComponent.WHEN_FOCUSED)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
            assertNotNull(key, "Enter is bound");
            Action action = item.getActionMap().get(key);
            action.actionPerformed(new ActionEvent(item, 0, "enter"));

            assertEquals(List.of("Exit"), picked);
        });
    }

    @Test
    void drawsTheHighlightedLabelInGold() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TitleMenuItem item = new TitleMenuItem("New Run", SIZE, cursor);
            item.setHighlighted(true);
            Dimension size = item.getPreferredSize();
            item.setSize(size);
            BufferedImage image = new BufferedImage(size.width, size.height,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            try {
                item.paint(g2);
            } finally {
                g2.dispose();
            }

            boolean gold = false;
            for (int y = 0; y < size.height && !gold; y++) {
                for (int x = 0; x < size.width && !gold; x++) {
                    gold = image.getRGB(x, y) == TitleMenuItem.HIGHLIGHT.getRGB();
                }
            }
            assertTrue(gold);
        });
    }
}
