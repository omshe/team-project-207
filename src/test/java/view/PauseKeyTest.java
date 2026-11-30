package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import interface_adapter.pause.PauseMenuController;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import org.junit.jupiter.api.Test;

/** Checks that plain Escape pauses and Shift+Escape (cancel a drawing) does not. */
class PauseKeyTest {
    private final List<String> calls = new ArrayList<>();
    private final JPanel arena = new JPanel();

    PauseKeyTest() {
        PauseKey.bind(arena, new PauseMenuController(
                () -> calls.add("pause"), () -> calls.add("resume"), () -> calls.add("quit")));
    }

    @Test
    void plainEscapePausesTheRun() {
        Object action = arena.getInputMap(JComponent.WHEN_FOCUSED)
                .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));

        arena.getActionMap().get(action)
                .actionPerformed(new ActionEvent(arena, ActionEvent.ACTION_PERFORMED, ""));

        assertEquals(List.of("pause"), calls);
    }

    @Test
    void escapeWhileHoldingShiftToDrawIsNotBound() {
        assertNull(arena.getInputMap(JComponent.WHEN_FOCUSED).get(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, InputEvent.SHIFT_DOWN_MASK)));
    }
}
