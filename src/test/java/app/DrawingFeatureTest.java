package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.GamePanel;

/** Checks the drawing behavior at this layer. */
class DrawingFeatureTest {
    private static final String MODE = "spellbook.developmentCasting";

    @Test
    void onlyTheSelectedModeReceivesPrimaryMouseInput() throws Exception {
        final String previous = System.getProperty(MODE);
        try {
            SwingUtilities.invokeAndWait(() -> {
                final AtomicInteger casts = new AtomicInteger();
                final MouseAdapter caster = new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent event) {
                        casts.incrementAndGet();
                    }
                };
                System.clearProperty(MODE);
                final GamePanel drawingPanel = DrawingCaptureIntegrationTest.panel();
                final Optional<DrawingFeature> drawing = DrawingFeature.installRecognition(
                        drawingPanel, caster, Set.of("fireball"), (id, x, y) -> {});
                assertTrue(drawing.isPresent());
                try {
                    DrawingCaptureIntegrationTest.shift(drawingPanel, true, 1);
                    DrawingCaptureIntegrationTest.mouse(drawingPanel, true, 24, 24, 2);
                    assertEquals(0, casts.get());
                } finally {
                    drawing.orElseThrow().close();
                }
                assertEquals(0, drawingPanel.getKeyListeners().length);
                assertEquals(0, drawingPanel.getMouseMotionListeners().length);

                System.setProperty(MODE, "true");
                final GamePanel developmentPanel = DrawingCaptureIntegrationTest.panel();
                assertTrue(DrawingFeature.installRecognition(developmentPanel, caster,
                        Set.of("fireball"), (id, x, y) -> {}).isEmpty());
                assertTrue(Arrays.asList(developmentPanel.getMouseListeners()).contains(caster));
                assertEquals(0, developmentPanel.getKeyListeners().length);
                DrawingCaptureIntegrationTest.mouse(developmentPanel, true, 24, 24, 3);
                assertEquals(1, casts.get());
            });
        } finally {
            restoreMode(previous);
        }
    }

    private static void restoreMode(String previous) {
        if (previous == null) {
            System.clearProperty(MODE);
        } else {
            System.setProperty(MODE, previous);
        }
    }
}
