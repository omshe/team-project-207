package interface_adapter.drawing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.CapturedDrawing;
import use_case.prepare_spell.CapturedDrawing.CleanImage;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;

/** Checks the drawing behavior at this layer. */
class DrawingImageHandoffAdapterTest {
    @Test
    void imageCopiesInputAndOutputWhileOriginalSubmissionIsPreserved() {
        final List<DrawingSubmission> entries = new ArrayList<>();
        final DrawingController controller = new DrawingController(new DrawingCaptureInteractor(
                new DrawingPresenter(new DrawingViewModel(), () -> 0),
                submission -> entries.add(submission)));
        final Surface surface = new Surface(10, 8, 2, 2, 0, 0, 1, 1);
        controller.dispatch(Event.ARM, surface, 0, 0, 1);
        controller.dispatch(Event.PRESS, surface, 2, 4, 2);
        controller.dispatch(Event.SUBMIT, surface, 0, 0, 3);

        final byte[] samples = new byte[80];
        samples[42] = (byte) 255;
        final DrawingImageHandoffAdapter adapter = new DrawingImageHandoffAdapter(input -> {
            assertEquals(2, input.horizontal(0, 0));
            assertEquals(4, input.vertical(0, 0));
            assertEquals(10, input.width());
            assertEquals(8, input.height());
            return samples;
        });

        final CapturedDrawing capture = adapter.prepare(entries.get(0));
        assertSame(entries.get(0), capture.submission());
        samples[42] = 0;
        capture.cleanImage().grayscale()[42] = 0;
        assertEquals(255, Byte.toUnsignedInt(capture.cleanImage().grayscale()[42]));
        assertThrows(IllegalArgumentException.class, () -> new CleanImage(10, 8, new byte[79]));
        final CleanImage wrongSize = new CleanImage(8, 10, new byte[80]);
        assertThrows(IllegalArgumentException.class,
                () -> new CapturedDrawing(capture.submission(), wrongSize));
    }
}
