package interface_adapter.screen;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Stores which screen the window shows and whether the window should close, and notifies the
 * view when presenters change either.
 */
public final class ScreenViewModel {
    /** Property fired after {@link #setActiveScreen(Screen)}; its new value is the screen. */
    public static final String ACTIVE_SCREEN = "activeScreen";
    /** Property fired by {@link #requestClose()}. */
    public static final String CLOSE_REQUESTED = "closeRequested";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile Screen activeScreen;

    /**
     * Creates the view model.
     *
     * @param initialScreen the screen shown when the window first opens; must not be null
     */
    public ScreenViewModel(Screen initialScreen) {
        this.activeScreen = initialScreen;
    }

    /**
     * Returns the screen the window should show now.
     *
     * @return the active screen; never null
     */
    public Screen getActiveScreen() {
        return activeScreen;
    }

    /**
     * Makes a screen the active one and notifies {@link #ACTIVE_SCREEN} listeners on the calling
     * thread, even if it was already active.
     *
     * @param screen the screen to show; must not be null
     */
    public void setActiveScreen(Screen screen) {
        activeScreen = screen;
        support.firePropertyChange(ACTIVE_SCREEN, null, screen);
    }

    /** Asks the view to close the window, notifying {@link #CLOSE_REQUESTED} listeners. */
    public void requestClose() {
        support.firePropertyChange(CLOSE_REQUESTED, null, Boolean.TRUE);
    }

    /**
     * Registers a listener for one property, notified on the thread that changes it.
     *
     * @param property {@link #ACTIVE_SCREEN} or {@link #CLOSE_REQUESTED}
     * @param listener observer to notify
     */
    public void addPropertyChangeListener(String property, PropertyChangeListener listener) {
        support.addPropertyChangeListener(property, listener);
    }

    /**
     * Removes a listener registered for one property.
     *
     * @param property the property it was registered for
     * @param listener observer whose registration should be removed
     */
    public void removePropertyChangeListener(String property, PropertyChangeListener listener) {
        support.removePropertyChangeListener(property, listener);
    }
}
