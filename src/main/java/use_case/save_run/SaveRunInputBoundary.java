package use_case.save_run;

/** Accepts requests to save unfinished progress. */
public interface SaveRunInputBoundary {
    /**
     * Handles one request and reports its outcome through the output boundary.
     * Missing requests and expected data-access failures are presented, not thrown.
     *
     * @param inputData request to save the unfinished run, or null for an invalid request
     */
    void execute(SaveRunInputData inputData);
}
