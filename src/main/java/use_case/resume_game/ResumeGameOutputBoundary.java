package use_case.resume_game;

/** Receives the result of resuming a run. Implemented by the presenter. */
public interface ResumeGameOutputBoundary {
    /**
     * Shows that the run has resumed: the pause menu disappears and the arena advances again.
     * Called once per resume, on the thread that asked for it. Implementations prepare the
     * display and must not change the game.
     */
    void prepareSuccessView();
}
