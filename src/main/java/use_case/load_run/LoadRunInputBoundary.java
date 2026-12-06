package use_case.load_run;

/** Accepts requests to load unfinished progress. */
public interface LoadRunInputBoundary {
    /**
     * Handles one request and reports its outcome through the output boundary.
     * Missing requests and expected data-access failures are presented, not thrown.
     *
     * @param inputData request to load the unfinished run, or null for an invalid request
     */
    void execute(LoadRunInputData inputData);
}
