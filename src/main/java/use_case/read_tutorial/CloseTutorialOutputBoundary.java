package use_case.read_tutorial;

/** Receives the result of leaving the tutorial. Implemented by the presenter. */
public interface CloseTutorialOutputBoundary {
    /**
     * Shows that the tutorial is closed: the main menu appears again in its place. Called once
     * per closing, on the thread that asked for it. Implementations prepare the display and
     * must not change the game.
     */
    void prepareSuccessView();
}
