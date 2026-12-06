package use_case.retry_run;

/** Presents the progress and the outcome of retrying after a defeat. */
public interface RetryRunOutputBoundary {
    /**
     * Shows that the fresh run is being prepared, so the death screen's choices wait. Always
     * followed by exactly one of {@link #prepareSuccessView()} or
     * {@link #prepareFailView(String)}.
     */
    void prepareWorkingView();

    /** Shows the fresh run's arena so play can begin. The ended run is gone by now. */
    void prepareSuccessView();

    /**
     * Shows why no fresh run started. The ended run and its death screen stay as they were, so
     * the player can try again or quit.
     *
     * @param message what went wrong, ready to show
     */
    void prepareFailView(String message);
}
