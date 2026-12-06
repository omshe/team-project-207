package interface_adapter.shield;

/**
 * Holds the latest {@link ShieldState} for the view.
 *
 * <p>Threading: the presenter sets the state on the game-loop thread and the view reads it on
 * Swing's thread, so the reference is {@code volatile}. Each state is immutable, so a reader
 * always sees a complete snapshot. The panel repaints every tick, so no change events are
 * needed.
 */
public class ShieldViewModel {
    private volatile ShieldState state = ShieldState.ready();

    /**
     * Returns the latest snapshot.
     *
     * @return the current state; never {@code null}
     */
    public ShieldState getState() {
        return state;
    }

    /**
     * Publishes a new snapshot.
     *
     * @param state the new state; must not be null
     */
    public void setState(ShieldState state) {
        this.state = state;
    }
}
