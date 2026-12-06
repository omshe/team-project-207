package interface_adapter.game_over;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Stores what the death screen shows about retrying, and notifies it of changes. One is shared
 * by every run's death screen, so a screen should stop listening once it is taken down.
 */
public final class RetryRunViewModel {
    /** Property fired after {@link #setState(RetryRunState)}; its new value is the state. */
    public static final String STATE = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile RetryRunState state = RetryRunState.IDLE;

    /**
     * Returns what to show about retrying.
     *
     * @return the current state; {@link RetryRunState#IDLE} until Retry is first chosen
     */
    public RetryRunState getState() {
        return state;
    }

    /**
     * Replaces the state and notifies listeners on the calling thread.
     *
     * @param newState what to show; must not be null
     */
    public void setState(RetryRunState newState) {
        state = newState;
        support.firePropertyChange(STATE, null, newState);
    }

    /**
     * Registers a listener for {@link #STATE}, notified on the thread that changes it.
     *
     * @param listener observer to notify
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(STATE, listener);
    }

    /**
     * Stops notifying a listener registered with
     * {@link #addPropertyChangeListener(PropertyChangeListener)}. Unknown listeners are
     * ignored.
     *
     * @param listener observer to forget
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(STATE, listener);
    }
}
