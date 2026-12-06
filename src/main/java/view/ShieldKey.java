package view;

import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * Records whether the shield key (Space) is held. Runs on Swing's thread; the game loop reads
 * the flag each tick. It never changes the game itself.
 */
public class ShieldKey extends KeyAdapter {
    private volatile boolean held;

    private final FocusListener focus = new FocusAdapter() {
        @Override
        public void focusLost(FocusEvent event) {
            held = false;
        }
    };

    /**
     * Returns a listener that releases the key when the watched component loses focus. Add it
     * to the same component as this key listener: a release that happens while focus is
     * elsewhere (for example on the pause menu) never reaches it, and would otherwise leave the
     * shield up.
     *
     * @return the focus listener; always the same instance
     */
    public FocusListener focus() {
        return focus;
    }

    /**
     * Returns whether Space is held.
     *
     * @return {@code true} from a Space press until its release or a loss of focus
     */
    public boolean isHeld() {
        return held;
    }

    @Override
    public void keyPressed(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.VK_SPACE) {
            held = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.VK_SPACE) {
            held = false;
        }
    }
}
