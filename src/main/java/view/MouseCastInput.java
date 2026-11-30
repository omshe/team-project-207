package view;

import interface_adapter.cast_spell.CastSpellController;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.function.BiConsumer;
import javax.swing.SwingUtilities;

/**
 * Captures a left-button press on the game surface for development casting.
 */
public final class MouseCastInput extends MouseAdapter {
    private final BiConsumer<Integer, Integer> castAt;

    /**
     * Creates the development mouse adapter for a fixed view with origin (0, 0).
     *
     * @param controller queues requests for processing on the game-loop thread
     * @param spellId the development spell identifier, supplied by application wiring
     * @throws NullPointerException if controller or spellId is null
     */
    public MouseCastInput(CastSpellController controller, String spellId) {
        Objects.requireNonNull(controller);
        Objects.requireNonNull(spellId);
        castAt = (x, y) -> controller.queueCast(spellId, x, y);
    }

    /**
     * Captures the cursor for a spell bound to the displayed viewport.
     *
     * @param castAt receives the logical screen coordinates at the press
     * @throws NullPointerException if the callback is null
     */
    public MouseCastInput(BiConsumer<Integer, Integer> castAt) {
        this.castAt = Objects.requireNonNull(castAt);
    }

    /**
     * Queues one request per left-button press and requests keyboard focus for the surface.
     * Other buttons are ignored. Holding, dragging, releasing, and click notifications
     * do not enqueue further requests because only the press handler is overridden.
     * Called on Swing's event thread; neither use case runs on this thread.
     *
     * @param event the mouse press relative to the game surface
     */
    @Override
    public void mousePressed(MouseEvent event) {
        if (SwingUtilities.isLeftMouseButton(event)) {
            event.getComponent().requestFocusInWindow();
            castAt.accept(event.getX(), event.getY());
        }
    }
}
