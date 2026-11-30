package use_case.pause_game;

/** Receives the result of pausing a run. Implemented by the presenter. */
public interface PauseGameOutputBoundary {
    /**
     * Shows that the run is paused: the arena stops advancing and the pause menu appears over
     * it. Called once per pause, on the thread that asked for it. Implementations prepare the
     * display and must not change the game.
     */
    void prepareSuccessView();
}
