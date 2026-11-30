package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Surface;
import interface_adapter.drawing.DrawingPresenter;
import interface_adapter.drawing.DrawingViewModel;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;

/** Checks the drawing behavior at this layer. */
class DrawingInputTest {
    private final JPanel panel = new JPanel();
    private final List<DrawingSubmission> submissions = new ArrayList<>();
    private final DrawingViewModel model = new DrawingViewModel();
    private final DrawingInput input = new DrawingInput(new DrawingController(
            new DrawingCaptureInteractor(new DrawingPresenter(model, () -> 100),
                    drawing -> submissions.add(drawing))),
            () -> new Surface(100, 80, 1, 1, 0, 0, 1, 1));
    private long clock;

    @Test
    void onlyLeftShiftAndPrimaryInputCanSubmitSeparatedStrokes() {
        pressShift(KeyEvent.KEY_LOCATION_RIGHT);
        pressMouse(MouseEvent.BUTTON1);
        releaseMouse(MouseEvent.BUTTON1);
        releaseShift(KeyEvent.KEY_LOCATION_RIGHT);
        pressShift(KeyEvent.KEY_LOCATION_LEFT);
        pressMouse(MouseEvent.BUTTON3);
        releaseMouse(MouseEvent.BUTTON3);
        pressMouse(MouseEvent.BUTTON1);
        input.mouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, MouseEvent.NOBUTTON,
                MouseEvent.BUTTON1_DOWN_MASK));
        releaseMouse(MouseEvent.BUTTON1);
        releaseShift(KeyEvent.KEY_LOCATION_RIGHT);
        pressMouse(MouseEvent.BUTTON1);
        releaseMouse(MouseEvent.BUTTON1);
        assertTrue(submissions.isEmpty());
        releaseShift(KeyEvent.KEY_LOCATION_LEFT);
        assertEquals(2, submissions.get(0).strokes().size());
        assertEquals(2, submissions.get(0).strokes().get(0).points().size());
        assertEquals(1, submissions.get(0).strokes().get(1).points().size());
    }

    @Test
    void focusReturnDoesNotRestoreOldInkOrAllowHeldShiftRepeatToSubmit() {
        pressShift(KeyEvent.KEY_LOCATION_LEFT);
        pressMouse(MouseEvent.BUTTON1);
        input.refresh();
        assertEquals(1, model.state().live().size());
        input.focus().focusLost(new FocusEvent(panel, FocusEvent.FOCUS_LOST));
        input.focus().focusGained(new FocusEvent(panel, FocusEvent.FOCUS_GAINED));
        pressShift(KeyEvent.KEY_LOCATION_LEFT);
        pressMouse(MouseEvent.BUTTON1);
        input.refresh();
        assertTrue(model.state().live().isEmpty());
        releaseShift(KeyEvent.KEY_LOCATION_LEFT);
        assertTrue(submissions.isEmpty());
        pressShift(KeyEvent.KEY_LOCATION_LEFT);
        pressMouse(MouseEvent.BUTTON1);
        releaseShift(KeyEvent.KEY_LOCATION_LEFT);
        assertEquals(1, submissions.size());
    }

    private MouseEvent mouse(int eventId, int button, int modifiers) {
        ++clock;
        return new MouseEvent(panel, eventId, clock, modifiers, 20, 20, 1, false,
                button);
    }

    private void pressMouse(int button) {
        input.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, button, 0));
    }

    private void releaseMouse(int button) {
        input.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, button, 0));
    }

    private void pressShift(int location) {
        input.keys().keyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, ++clock, 0,
                KeyEvent.VK_SHIFT, KeyEvent.CHAR_UNDEFINED, location));
    }

    private void releaseShift(int location) {
        input.keys().keyReleased(new KeyEvent(panel, KeyEvent.KEY_RELEASED, ++clock, 0,
                KeyEvent.VK_SHIFT, KeyEvent.CHAR_UNDEFINED, location));
    }
}
