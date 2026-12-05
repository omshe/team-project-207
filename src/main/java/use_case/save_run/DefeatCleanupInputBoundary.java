package use_case.save_run;

/** Receives a confirmed defeat event or a retry of its failed cleanup. */
public interface DefeatCleanupInputBoundary {
    /**
     * Removes unfinished progress after defeat and presents success or failure.
     * Call only for the active run's defeat; serialize with all other persistence operations.
     */
    void execute();
}
