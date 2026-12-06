package interface_adapter.game_over;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Stores the finished run's results for the death screen and notifies it when they change. */
public final class RunResultsViewModel {
    /** Property fired after {@link #setState(RunResultsState)}; its new value is the state. */
    public static final String STATE = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile RunResultsState state = RunResultsState.NONE;

    /**
     * Returns the results to show.
     *
     * @return the current state; {@link RunResultsState#NONE} until a run ends
     */
    public RunResultsState getState() {
        return state;
    }

    /**
     * Replaces the results and notifies listeners on the calling thread.
     *
     * @param newState the results to show; must not be null
     */
    public void setState(RunResultsState newState) {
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
