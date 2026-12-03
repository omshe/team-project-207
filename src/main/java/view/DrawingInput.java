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
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Translates Swing keyboard, mouse and interruption signals into drawing input. */
public final class DrawingInput extends MouseAdapter {
    private final DrawingController controller;
    private final Supplier<Surface> surface;
    private final BooleanSupplier penDown;
    private boolean cancellingWithEscape;
    private final KeyListener keys = new KeyAdapter() {
        @Override
        public void keyPressed(KeyEvent event) {
            if (event.getKeyCode() == KeyEvent.VK_ESCAPE
                    && (cancellingWithEscape || penDown.getAsBoolean())) {
                // Consume repeats until key-up so Swing's pause binding cannot also fire.
                event.consume();
                if (!cancellingWithEscape) {
                    cancellingWithEscape = true;
                    controller.dispatch(Event.CANCEL, null, 0, 0, event.getWhen());
                }
            }
        }

        @Override
        public void keyReleased(KeyEvent event) {
            if (event.getKeyCode() == KeyEvent.VK_ESCAPE && cancellingWithEscape) {
                cancellingWithEscape = false;
                event.consume();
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
     * @param penDown whether capture currently owns a pressed pen
     * @throws NullPointerException if a collaborator is null
     */
    public DrawingInput(DrawingController controller, Supplier<Surface> surface,
                        BooleanSupplier penDown) {
        this.penDown = Objects.requireNonNull(penDown);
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
        cancellingWithEscape = false;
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
}
