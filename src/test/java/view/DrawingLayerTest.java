package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import interface_adapter.drawing.DrawingPresenter;
import interface_adapter.drawing.DrawingViewModel;
import interface_adapter.drawing.RecognitionPresenter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor.Outcome;

/**
 * Checks the drawing behavior at this layer: live ink, the fade of a submitted drawing, and the
 * fizzle of one that does not become a spell.
 */
class DrawingLayerTest {
    private static final Surface SURFACE = new Surface(100, 100, 1, 1, 0, 0, 1, 1);
    private final AtomicLong clock = new AtomicLong();
    private final DrawingViewModel model = new DrawingViewModel();
    private final DrawingLayer layer = new DrawingLayer(model, () -> clock.get());
    private final DrawingPresenter presenter = new DrawingPresenter(model, () -> clock.get());
    private final List<DrawingSubmission> submitted = new ArrayList<>();
    private final DrawingController controller = new DrawingController(
            new DrawingCaptureInteractor(presenter, gesture -> submitted.add(gesture)));
    private final RecognitionPresenter recognition = new RecognitionPresenter(presenter,
            task -> task.run(), (spell, x, y) -> {});

    @Test
    void newDragReplacesPreviousInkAndFadesAtThreeHundredMillis() {
        controller.dispatch(Event.PRESS, SURFACE, 16, 20, 2);
        controller.dispatch(Event.RELEASE, SURFACE, 26, 20, 3);
        controller.dispatch(Event.PRESS, SURFACE, 70, 20, 4);
        controller.dispatch(Event.DRAG, SURFACE, 80, 20, 5);
        controller.dispatch(Event.REFRESH, SURFACE, 0, 0, 5);
        final BufferedImage live = paint();
        assertEquals(Color.BLACK.getRGB(), live.getRGB(18, 20));
        assertNotEquals(Color.BLACK.getRGB(), live.getRGB(75, 20));
        assertEquals(Color.BLACK.getRGB(), live.getRGB(40, 20));
        controller.dispatch(Event.RELEASE, SURFACE, 80, 20, 6);
        clock.set(150_000_000L);
        assertNotEquals(Color.BLACK.getRGB(), paint().getRGB(75, 20));
        clock.set(300_000_000L);
        assertEquals(Color.BLACK.getRGB(), paint().getRGB(75, 20));
    }

    @Test
    void submittedDrawingOnlyFadesWithNoLabel() {
        draw(SURFACE);
        clock.set(150_000_000L);
        final BufferedImage fading = paint();

        assertEquals(0, count(fading, FeedbackToast.TEXT));
        assertEquals(0, count(fading, DrawingLayer.FIZZLE_TEXT));
    }

    @Test
    void unrecognizedDrawingFizzlesOverWhereItWasDrawnThenClears() {
        final Surface wide = new Surface(400, 300, 1, 1, 0, 0, 1, 1);
        draw(wide);
        clock.set(40_000_000L);
        recognition.finish(submitted.get(0), Outcome.REDRAW, "");
        clock.set(100_000_000L);

        final BufferedImage fizzling = paint(400, 300);
        assertTrue(count(fizzling, DrawingLayer.FIZZLE_TEXT) > 0);
        assertTrue(model.state().fizzled());

        clock.set(40_000_000L + DrawingLayer.FIZZLE_NANOS);
        final BufferedImage over = paint(400, 300);
        assertEquals(0, count(over, DrawingLayer.FIZZLE_TEXT));
        assertEquals(Color.BLACK.getRGB(), over.getRGB(120, 150), "the ink is gone too");
    }

    @Test
    void fizzleTextStaysOnScreenNearAnEdge() {
        final Surface wide = new Surface(400, 300, 1, 1, 0, 0, 1, 1);
        controller.dispatch(Event.PRESS, wide, 330, 6, 2);
        controller.dispatch(Event.DRAG, wide, 396, 10, 3);
        controller.dispatch(Event.RELEASE, wide, 396, 10, 4);
        recognition.finish(submitted.get(0), Outcome.REDRAW, "");
        clock.set(100_000_000L);

        final BufferedImage canvas = paint(400, 300);
        int rightmost = -1;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                if (canvas.getRGB(x, y) == DrawingLayer.FIZZLE_TEXT.getRGB()) {
                    rightmost = Math.max(rightmost, x);
                }
            }
        }
        assertTrue(rightmost > 0 && rightmost < 400 - 8, "rightmost " + rightmost);
    }

    /** Draws one horizontal stroke across the middle of the surface and releases it. */
    private void draw(Surface surface) {
        controller.dispatch(Event.PRESS, surface, 60, 150, 2);
        controller.dispatch(Event.DRAG, surface, 120, 150, 3);
        controller.dispatch(Event.DRAG, surface, 180, 150, 4);
        controller.dispatch(Event.RELEASE, surface, 180, 150, 5);
    }

    private static int count(BufferedImage image, Color color) {
        int found = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == color.getRGB()) {
                    found++;
                }
            }
        }
        return found;
    }

    private BufferedImage paint() {
        return paint(100, 100);
    }

    private BufferedImage paint(int width, int height) {
        final BufferedImage target = new BufferedImage(width, height,
                BufferedImage.TYPE_INT_RGB);
        final Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.ORANGE);
            layer.paint(graphics, target.getWidth(), target.getHeight());
            assertEquals(Color.ORANGE, graphics.getColor());
        } finally {
            graphics.dispose();
        }
        return target;
    }
}
