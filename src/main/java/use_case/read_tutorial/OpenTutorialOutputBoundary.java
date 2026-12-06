package use_case.read_tutorial;

/** Receives the result of opening the tutorial. Implemented by the presenter. */
public interface OpenTutorialOutputBoundary {
    /**
     * Shows that the tutorial is open: it replaces the main menu. Called once per opening, on
     * the thread that asked for it. Implementations prepare the display and must not change
     * the game.
     */
    void prepareSuccessView();
}
