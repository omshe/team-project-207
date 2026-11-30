package use_case.start_run;

/** Receives the result of starting a run. Implemented by the presenter. */
public interface StartRunOutputBoundary {
    /**
     * Shows that a run has started: the arena replaces the main menu. Called once per start, on
     * the thread that asked for it. Implementations prepare the display and must not change the
     * game.
     */
    void prepareSuccessView();
}
