package use_case.save_run;

/** Receives the outcome of an unfinished-run save. */
public interface SaveRunOutputBoundary {
    /**
     * Reports a completed save; this is the only outcome that permits closing after a save.
     *
     * @param outputData non-null identity and wave of the successfully saved run
     */
    void prepareSuccessView(SaveRunOutputData outputData);

    /**
     * Reports a failure without closing the game or discarding live progress.
     *
     * @param message non-blank explanation of why progress was not saved
     */
    void prepareFailView(String message);
}
