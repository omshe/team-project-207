package use_case.quit_game;

/** Quits the game when the player chooses Exit on the main menu. */
public interface QuitGameInputBoundary {
    /**
     * Requests exit. A persistence-aware implementation closes only after saving succeeds,
     * or presents a failure and permits retry. Completion may be asynchronous; no result
     * is returned to the caller.
     */
    void execute();
}
