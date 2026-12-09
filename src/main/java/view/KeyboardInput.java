package view;

import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * Records which movement keys are held (WASD or arrow keys).
 * Runs on Swing's thread; the game loop reads the flags each tick. It never changes the game
 * itself.
 */
public class KeyboardInput extends KeyAdapter {
    private volatile boolean up;
    private volatile boolean down;
    private volatile boolean left;
    private volatile boolean right;
    private final FocusListener focus = new FocusAdapter() {
        @Override
        public void focusLost(FocusEvent event) {
            releaseAll();
        }
    };

    /**
     * Returns a listener that releases every key when the watched component loses focus. Add it
     * to the same component as this key listener: a key released while focus is elsewhere (for
     * example on the pause menu) never reaches it, and would otherwise stay held.
     *
     * @return the focus listener; always the same instance
     */
    public FocusListener focus() {
        return focus;
    }

    /** Marks every movement key as released. */
    public void releaseAll() {
        up = false;
        down = false;
        left = false;
        right = false;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        set(e.getKeyCode(), true);
    }

    @Override
    public void keyReleased(KeyEvent e) {
        set(e.getKeyCode(), false);
    }

    private void set(int keyCode, boolean held) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                up = held;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                down = held;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                left = held;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                right = held;
                break;
            default:
                break;
        }
    }

    /**
     * Reports whether an up key is held.
     *
     * @return true while W or the up arrow is held
     */
    public boolean isUp() {
        return up;
    }

    /**
     * Reports whether a down key is held.
     *
     * @return true while S or the down arrow is held
     */
    public boolean isDown() {
        return down;
    }

    /**
     * Reports whether a left key is held.
     *
     * @return true while A or the left arrow is held
     */
    public boolean isLeft() {
        return left;
    }

    /**
     * Reports whether a right key is held.
     *
     * @return true while D or the right arrow is held
     */
    public boolean isRight() {
        return right;
    }
}
