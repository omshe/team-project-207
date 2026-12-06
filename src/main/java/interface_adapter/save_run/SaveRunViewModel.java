package interface_adapter.save_run;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;

/** Stores immutable save display state and publishes changes to observers. */
public final class SaveRunViewModel {
    private volatile SaveRunState state = new SaveRunState();
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    /** Creates an initial state with no successful save. */
    public SaveRunViewModel() {
    }

    /**
     * Returns the latest complete display state.
     *
     * @return non-null immutable state
     */
    public SaveRunState getState() {
        return state;
    }

    /**
     * Replaces display state without notifying observers.
     *
     * @param state non-null replacement state
     * @throws NullPointerException if state is null
     */
    public void setState(SaveRunState state) {
        this.state = Objects.requireNonNull(state);
    }

    /** Publishes the current state, including repeated failures, on the calling thread. */
    public void firePropertyChanged() {
        support.firePropertyChange("state", null, state);
    }

    /**
     * Registers an observer on the publishing thread; views must handle their own UI dispatch.
     *
     * @param listener observer to notify; null is ignored
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Removes one registration of an observer.
     *
     * @param listener observer to remove; null or unregistered listeners are ignored
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }
}
