package interface_adapter.game_over;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Stores what the death screen shows about saving the run card, and notifies it of changes. */
public final class RunCardViewModel {
    /** Property fired after {@link #setState(RunCardState)}; its new value is the state. */
    public static final String STATE = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile RunCardState state = RunCardState.IDLE;

    /**
     * Returns what to show about saving the card.
     *
     * @return the current state; {@link RunCardState#IDLE} until the first save starts
     */
    public RunCardState getState() {
        return state;
    }

    /**
     * Replaces the state and notifies listeners on the calling thread, which may not be the
     * user interface's thread.
     *
     * @param newState what to show; must not be null
     */
    public void setState(RunCardState newState) {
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
}
