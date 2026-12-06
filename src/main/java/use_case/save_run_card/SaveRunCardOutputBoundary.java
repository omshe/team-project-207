package use_case.save_run_card;

/**
 * Receives the progress and outcome of saving a run card. Implemented by the presenter. Calls
 * arrive on the thread that runs the use case, not necessarily the user interface's thread.
 * Implementations prepare the display and must not change the game.
 */
public interface SaveRunCardOutputBoundary {
    /** Shows that the card is being generated. May be skipped when a generated card is reused. */
    void prepareGeneratingView();

    /** Shows that the generated card is being written to its destination. */
    void prepareSavingView();

    /**
     * Shows that the card was saved, with a preview and where it went.
     *
     * @param outputData the saved card and its destination; never null
     */
    void prepareSuccessView(SaveRunCardOutputData outputData);

    /**
     * Shows that the card could not be generated or saved. The run's results are unchanged, so
     * the player can try again.
     *
     * @param message what went wrong and what the player can do, as one or two sentences
     */
    void prepareFailView(String message);
}
