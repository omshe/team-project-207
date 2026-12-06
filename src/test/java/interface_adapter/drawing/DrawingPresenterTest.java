package interface_adapter.drawing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;

/** Checks the drawing behavior at this layer. */
class DrawingPresenterTest {
    @Test
    void previewIsCoalescedAndSubmissionMovesLiveInkIntoFrozenDisplay() {
        final DrawingViewModel model = new DrawingViewModel();
        final DrawingController controller = new DrawingController(new DrawingCaptureInteractor(
                new DrawingPresenter(model, () -> 100), submission -> true));
        final AtomicInteger changes = new AtomicInteger();
        model.addListener(event -> changes.incrementAndGet());
        final Surface viewport = new Surface(80, 60, 1, 1, 0, 0, 1, 1);
        controller.dispatch(Event.PRESS, viewport, 20, 20, 2);
        controller.dispatch(Event.DRAG, viewport, 30, 32, 3);
        assertEquals(1, changes.get());
        controller.dispatch(Event.REFRESH, viewport, 0, 0, 4);
        controller.dispatch(Event.REFRESH, viewport, 0, 0, 5);
        assertEquals(2, changes.get());
        assertTrue(model.state().penDown());
        assertEquals(30, model.state().live().get(0).horizontal(1));
        controller.dispatch(Event.RELEASE, viewport, 30, 32, 6);
        assertFalse(model.state().penDown());
        assertTrue(model.state().live().isEmpty());
        assertEquals(1, model.state().fading().size());
        assertEquals(100, model.state().fadeStarted());
        assertEquals("", model.state().message(), "the fading ink is the only confirmation");
        assertFalse(model.state().fizzled());
        controller.dispatch(Event.PRESS, viewport, 0, 0, 7);
        assertTrue(model.state().fading().isEmpty());
        assertTrue(model.state().message().isEmpty());
    }
}
