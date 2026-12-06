package use_case.save_run;

/** Presents saving, an exit failure, or permission to close the application. */
public interface ExitRunOutputBoundary {
    /** Displays that exiting is in progress and disables duplicate input. */
    void prepareWorkingView();

    /** Closes the application after persistence has succeeded or no active run exists. */
    void prepareSuccessView();

    /**
     * Leaves the application open and offers a retry with gameplay still frozen.
     *
     * @param message explanation of the persistence or snapshot failure
     */
    void prepareFailView(String message);
}
