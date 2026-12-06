package view;

import interface_adapter.pause.PauseMenuController;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Pauses the focused arena on plain Escape. During a drag the drawing listener consumes
 * Escape before Swing processes this key binding.
 */
public final class PauseKey {
    private static final String PAUSE_ACTION = "pause";

    private PauseKey() {
    }

    /**
     * Binds plain Escape on a component to pausing the run.
     *
     * @param arena      the component that has focus while a run is played; must not be null
     * @param controller receives the pause request; must not be null
     */
    public static void bind(JComponent arena, PauseMenuController controller) {
        arena.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), PAUSE_ACTION);
        arena.getActionMap().put(PAUSE_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                controller.pause();
            }
        });
    }
}
