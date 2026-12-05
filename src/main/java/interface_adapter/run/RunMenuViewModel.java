package interface_adapter.run;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;

/** Stores persistence prompts and task availability for placeholder controls. */
public final class RunMenuViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private RunMenuState state = new RunMenuState("", false, false);
    private boolean busy;
    private String cleanupMessage = "";

    /**
     * Returns the current persistence prompt.
     *
     * @return immutable prompt state
     */
    public RunMenuState getState() {
        return state;
    }

    /**
     * Replaces the prompt and notifies observers on the calling thread.
     *
     * @param state non-null replacement
     * @throws NullPointerException if state is null
     */
    public void setState(RunMenuState state) {
        this.state = Objects.requireNonNull(state);
        changed();
    }

    /**
     * Reports whether a persistence task is pending.
     *
     * @return true while input controls should be disabled
     */
    public boolean isBusy() {
        return busy;
    }

    /**
     * Publishes task availability on the calling thread.
     *
     * @param busy whether persistence work is pending
     */
    public void setBusy(boolean busy) {
        this.busy = busy;
        changed();
    }

    /**
     * Returns the separate defeat-cleanup error.
     *
     * @return display-ready error, empty after successful cleanup
     */
    public String getCleanupMessage() {
        return cleanupMessage;
    }

    /**
     * Publishes cleanup feedback without replacing the current screen or exit prompt.
     *
     * @param message display-ready error, or empty to hide feedback
     */
    public void setCleanupMessage(String message) {
        cleanupMessage = message;
        changed();
    }

    /**
     * Registers a display observer; callers marshal model updates to the UI thread.
     *
     * @param listener observer to notify
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    private void changed() {
        changes.firePropertyChange("state", null, state);
    }
}
