package view;

import interface_adapter.cast_spell.CastSpellController;
import java.awt.Component;
import java.awt.HeadlessException;
import java.awt.IllegalComponentStateException;
import java.awt.Point;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.function.BiConsumer;

/** Captures one cursor-aimed Crystal Burst request per E press on Swing's event thread. */
public final class CrystalCastInput extends KeyAdapter implements FocusListener {
    private final BiConsumer<Integer, Integer> castAt;
    private final Component surface;
    private boolean focused;
    private boolean pressed;

    /**
     * Creates the E-key adapter; register it as both key and focus listener on the surface.
     * Use for a fixed view with origin (0, 0).
     *
     * @param controller queues immutable requests without executing game rules
     * @param surface game surface whose current pointer position supplies the aim
     * @param spellId spell identifier selected by application wiring
     * @throws NullPointerException if a dependency is null
     */
    public CrystalCastInput(CastSpellController controller, Component surface, String spellId) {
        Objects.requireNonNull(controller);
        this.surface = Objects.requireNonNull(surface);
        Objects.requireNonNull(spellId);
        castAt = (x, y) -> controller.queueCast(spellId, x, y);
        focused = surface.isFocusOwner();
    }

    /**
     * Captures the cursor on a fresh E press for a spell bound to the displayed viewport.
     *
     * @param surface component supplying focus and pointer position
     * @param castAt receives the logical screen coordinates at the press
     * @throws NullPointerException if either dependency is null
     */
    public CrystalCastInput(Component surface, BiConsumer<Integer, Integer> castAt) {
        this.surface = Objects.requireNonNull(surface);
        this.castAt = Objects.requireNonNull(castAt);
        focused = surface.isFocusOwner();
    }

    /**
     * Captures the pointer only on the first E press; repeat events never enqueue more casts.
     * A missing, inaccessible or out-of-surface pointer consumes this press without casting.
     * Invalid or coincident gameplay aim remains the casting interactor's responsibility.
     *
     * @param event key input from the registered game surface
     */
    @Override
    public void keyPressed(KeyEvent event) {
        if (event.getComponent() != surface || event.getKeyCode() != KeyEvent.VK_E || pressed) {
            return;
        }
        pressed = true;
        if (!focused || !surface.isFocusOwner()) {
            return;
        }
        Point pointer;
        try {
            pointer = surface.getMousePosition();
        } catch (HeadlessException | IllegalComponentStateException | SecurityException exception) {
            return;
        }
        if (pointer != null && surface.contains(pointer)) {
            castAt.accept(pointer.x, pointer.y);
        }
    }

    /**
     * Rearms E after a release; unrelated keys cannot clear the repeat latch.
     *
     * @param event key release from the registered game surface
     */
    @Override
    public void keyReleased(KeyEvent event) {
        if (event.getComponent() == surface && event.getKeyCode() == KeyEvent.VK_E) {
            pressed = false;
        }
    }

    /**
     * Resumes accepting input without casting or clearing a possibly held E key.
     *
     * @param event focus notification for the registered game surface
     */
    @Override
    public void focusGained(FocusEvent event) {
        if (event.getComponent() == surface) {
            focused = true;
        }
    }

    /**
     * Suspends input and keeps the E latch until release, preventing a cast on focus return.
     * If a release happened outside the surface, release E once after focus returns to rearm.
     * Already queued legitimate requests are not removed from the shared casting queue.
     *
     * @param event focus notification for the registered game surface
     */
    @Override
    public void focusLost(FocusEvent event) {
        if (event.getComponent() == surface) {
            focused = false;
        }
    }
}
