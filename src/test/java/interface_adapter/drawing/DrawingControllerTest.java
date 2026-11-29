package interface_adapter.drawing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;

/** Checks the drawing behavior at this layer. */
class DrawingControllerTest {
    @Test
    void adapterPreservesInputClockAndIndependentDeviceAndWorldScales() {
        final DrawingViewModel model = new DrawingViewModel();
        final List<DrawingSubmission> submitted = new ArrayList<>();
        final DrawingController controller = new DrawingController(new DrawingCaptureInteractor(
                new DrawingPresenter(model, () -> 100), submission -> submitted.add(submission)));
        final Surface surface = new Surface(50, 50, 2, 3, -10, 100, 4, 5);
        controller.dispatch(Event.ARM, surface, 0, 0, 10);
        controller.dispatch(Event.PRESS, surface, 3, 6, 12);
        controller.dispatch(Event.SUBMIT, surface, 0, 0, 14);

        final DrawingSubmission drawing = submitted.get(0);
        assertEquals(12, drawing.strokes().get(0).points().get(0).timeMillis());
        assertEquals(2, drawing.viewport().displayScaleX());
        assertEquals(3, drawing.viewport().displayScaleY());
        assertEquals(2, drawing.aim().horizontal());
        assertEquals(130, drawing.aim().vertical());
    }
}
