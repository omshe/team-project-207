package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import interface_adapter.drawing.DrawingPresenter;
import interface_adapter.drawing.DrawingViewModel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;

/** Checks the drawing behavior at this layer. */
class DrawingLayerTest {
    private static final Surface SURFACE = new Surface(100, 100, 1, 1, 0, 0, 1, 1);
    private final AtomicLong clock = new AtomicLong();
    private final DrawingViewModel model = new DrawingViewModel();
    private final DrawingLayer layer = new DrawingLayer(model, () -> clock.get());
    private final DrawingController controller = new DrawingController(
            new DrawingCaptureInteractor(new DrawingPresenter(model, () -> clock.get()),
                    gesture -> true));

    @Test
    void screenAnchoredInkKeepsPenUpGapAndFadesAtThreeHundredMillis() {
        controller.dispatch(Event.ARM, SURFACE, 0, 0, 1);
        controller.dispatch(Event.PRESS, SURFACE, 16, 20, 2);
        controller.dispatch(Event.RELEASE, SURFACE, 20, 20, 3);
        controller.dispatch(Event.PRESS, SURFACE, 70, 20, 4);
        controller.dispatch(Event.DRAG, SURFACE, 80, 20, 5);
        controller.dispatch(Event.REFRESH, SURFACE, 0, 0, 5);
        final BufferedImage live = paint();
        assertNotEquals(Color.BLACK.getRGB(), live.getRGB(18, 20));
        assertNotEquals(Color.BLACK.getRGB(), live.getRGB(75, 20));
        assertEquals(Color.BLACK.getRGB(), live.getRGB(40, 20));
        controller.dispatch(Event.SUBMIT, SURFACE, 0, 0, 6);
        clock.set(150_000_000L);
        assertNotEquals(Color.BLACK.getRGB(), paint().getRGB(18, 20));
        clock.set(300_000_000L);
        assertEquals(Color.BLACK.getRGB(), paint().getRGB(18, 20));
    }

    private BufferedImage paint() {
        final BufferedImage target = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        final Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.ORANGE);
            layer.paint(graphics, target.getHeight());
            assertEquals(Color.ORANGE, graphics.getColor());
        } finally {
            graphics.dispose();
        }
        return target;
    }
}
