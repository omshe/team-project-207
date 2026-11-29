package view;

import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.function.Supplier;

/** Translates Swing keyboard, mouse and interruption signals into drawing input. */
public final class DrawingInput extends MouseAdapter {
    private final DrawingController controller;
    private final Supplier<Surface> surface;
    private final KeyListener keys = new KeyAdapter() {
        @Override
        public void keyPressed(KeyEvent event) {
            if (isLeftShift(event)) {
                dispatchKey(Event.ARM, event);
            } else if (event.getKeyCode() == KeyEvent.VK_ESCAPE) {
                controller.dispatch(Event.CANCEL, null, 0, 0, event.getWhen());
            }
        }

        @Override
        public void keyReleased(KeyEvent event) {
            if (isLeftShift(event)) {
                dispatchKey(Event.SUBMIT, event);
            }
        }
    };
    private final FocusListener focus = new FocusAdapter() {
        @Override
        public void focusLost(FocusEvent event) {
            interruptCapture();
        }
    };

    /**
     * Connects Swing input to capture with an injected displayed-viewport source.
     *
     * @param controller drawing input adapter
     * @param surface current logical viewport and displayed world conversion
     * @throws NullPointerException if a collaborator is null
     */
    public DrawingInput(DrawingController controller, Supplier<Surface> surface) {
        this.controller = Objects.requireNonNull(controller);
        this.surface = Objects.requireNonNull(surface);
    }

    /**
     * Returns key listener for the game surface.
     *
     * @return key listener for the game surface
     */
    public KeyListener keys() {
        return keys;
    }

    /**
     * Returns focus interruption listener for the game surface.
     *
     * @return focus interruption listener for the game surface
     */
    public FocusListener focus() {
        return focus;
    }

    /** Reports loss of the drawing surface or game window. */
    public void interruptCapture() {
        controller.dispatch(Event.INTERRUPT, null, 0, 0, 0);
    }

    /** Checks the viewport and publishes any coalesced drawing preview. */
    public void refresh() {
        controller.dispatch(Event.REFRESH, surface.get(), 0, 0, 0);
    }

    @Override
    public void mousePressed(MouseEvent event) {
        if (event.getButton() == MouseEvent.BUTTON1) {
            dispatchPointer(Event.PRESS, event);
        }
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        if ((event.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) {
            dispatchPointer(Event.DRAG, event);
        }
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (event.getButton() == MouseEvent.BUTTON1) {
            dispatchPointer(Event.RELEASE, event);
        }
    }

    @Override
    public void mouseExited(MouseEvent event) {
        dispatchPointer(Event.LEAVE, event);
    }

    private void dispatchPointer(Event role, MouseEvent event) {
        controller.dispatch(role, surface.get(), event.getX(), event.getY(), event.getWhen());
    }

    private void dispatchKey(Event role, KeyEvent event) {
        controller.dispatch(role, surface.get(), 0, 0, event.getWhen());
    }

    private static boolean isLeftShift(KeyEvent event) {
        return event.getKeyCode() == KeyEvent.VK_SHIFT
                && event.getKeyLocation() == KeyEvent.KEY_LOCATION_LEFT;
    }
}
