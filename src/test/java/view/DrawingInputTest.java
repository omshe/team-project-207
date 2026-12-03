package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Surface;
import interface_adapter.drawing.DrawingPresenter;
import interface_adapter.drawing.DrawingViewModel;
import interface_adapter.pause.PauseMenuController;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;

/** Exercises Swing input translation, interruption and Escape routing. */
class DrawingInputTest {
    private final TestPanel panel = new TestPanel();
    private final List<DrawingSubmission> submissions = new ArrayList<>();
    private final DrawingViewModel model = new DrawingViewModel();
    private final DrawingInput input = new DrawingInput(new DrawingController(
            new DrawingCaptureInteractor(new DrawingPresenter(model, () -> 100),
                    drawing -> submissions.add(drawing))),
            () -> new Surface(100, 80, 1, 1, 0, 0, 1, 1), () -> model.state().penDown());
    private long clock;

    @Test
    void onlyPrimaryReleaseSubmitsAndShiftHasNoEffect() {
        input.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3, 0, 1));
        input.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON3, 0, 20));
        assertTrue(submissions.isEmpty());
        press();
        drag();
        input.keys().keyPressed(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_SHIFT));
        input.keys().keyReleased(key(KeyEvent.KEY_RELEASED, KeyEvent.VK_SHIFT));
        input.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON3, 0, 20));
        assertTrue(submissions.isEmpty());
        release();
        release();
        assertEquals(1, submissions.size());
        press();
        drag();
        release();
        assertEquals(2, submissions.size());
    }

    @Test
    void focusLossAndLeavingSurfaceDiscardHeldDrags() {
        press();
        drag();
        input.refresh();
        assertFalse(model.state().live().isEmpty());
        input.focus().focusLost(new FocusEvent(panel, FocusEvent.FOCUS_LOST));
        input.focus().focusGained(new FocusEvent(panel, FocusEvent.FOCUS_GAINED));
        drag();
        release();
        assertTrue(model.state().live().isEmpty());
        press();
        input.mouseExited(mouse(MouseEvent.MOUSE_EXITED, MouseEvent.NOBUTTON, 0, 101));
        drag();
        release();
        assertTrue(submissions.isEmpty());
        press();
        drag();
        release();
        assertEquals(1, submissions.size());
    }

    @Test
    void escapeCancelsBeforeThePauseBindingAndIdleEscapeStillPauses() {
        AtomicInteger pauses = new AtomicInteger();
        panel.addKeyListener(input.keys());
        PauseKey.bind(panel, new PauseMenuController(pauses::incrementAndGet, () -> {}, () -> {}));
        press();
        panel.deliver(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE));
        panel.deliver(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE));
        panel.deliver(key(KeyEvent.KEY_RELEASED, KeyEvent.VK_ESCAPE));
        release();
        assertTrue(submissions.isEmpty());
        assertFalse(model.state().penDown());
        assertEquals(0, pauses.get());
        panel.deliver(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE));
        assertEquals(1, pauses.get());
    }

    private void press() {
        input.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 0, 10));
    }

    private void drag() {
        input.mouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, MouseEvent.NOBUTTON,
                MouseEvent.BUTTON1_DOWN_MASK, 20));
    }

    private void release() {
        input.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 0, 22));
    }

    private MouseEvent mouse(int eventId, int button, int modifiers, int x) {
        return new MouseEvent(panel, eventId, ++clock, modifiers, x, 20, 1, false, button);
    }

    private KeyEvent key(int id, int code) {
        return new KeyEvent(panel, id, ++clock, 0, code, KeyEvent.CHAR_UNDEFINED);
    }

    private static final class TestPanel extends JPanel {
        void deliver(KeyEvent event) {
            processKeyEvent(event);
        }
    }
}
