package use_case.quit_game;

/** Receives the result of quitting the game. Implemented by the presenter. */
public interface QuitGameOutputBoundary {
    /**
     * Shows that the game is quitting: the window should close and the program end. Called once
     * per quit, on the thread that asked for it. Implementations must not change the game.
     */
    void prepareSuccessView();
}
