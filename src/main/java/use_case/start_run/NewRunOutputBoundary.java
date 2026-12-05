package use_case.start_run;

/** Presents progress, confirmation, or a final outcome of starting a fresh run. */
public interface NewRunOutputBoundary {
    /** Displays that preparation is in progress and prevents duplicate menu input. */
    void prepareWorkingView();

    /** Asks whether existing unfinished progress may be replaced; nothing has changed. */
    void prepareConfirmationView();

    /** Shows the freshly activated arena so gameplay can begin. */
    void prepareSuccessView();

    /**
     * Displays a failure without starting gameplay.
     *
     * @param message explanation of the failure
     */
    void prepareFailView(String message);
}
