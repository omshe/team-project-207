package interface_adapter.game;

/**
 * Holds the latest GameState for the view.
 * Written by the game loop thread, read by Swing's thread, so the reference is volatile.
 * GameState is immutable, so the view always sees a complete snapshot.
 */
public class GameViewModel {
    private volatile GameState state;

    /**
     * Creates the view model.
     *
     * @param initialState what the view shows before the first tick
     */
    public GameViewModel(GameState initialState) {
        this.state = initialState;
    }

    /**
     * Returns the latest snapshot; safe to call from any thread.
     *
     * @return the snapshot the view should draw
     */
    public GameState getState() {
        return state;
    }

    /**
     * Replaces the snapshot the view draws; safe to call from any thread.
     *
     * @param state the new snapshot
     */
    public void setState(GameState state) {
        this.state = state;
    }
}
