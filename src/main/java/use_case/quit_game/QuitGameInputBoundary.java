package use_case.quit_game;

/** Quits the game when the player chooses Exit on the main menu. */
public interface QuitGameInputBoundary {
    /**
     * Quits the game. Callers may expect the output boundary's success view to be prepared
     * exactly once before this returns; nothing is returned to the caller.
     */
    void execute();
}
