package use_case.save_run;

/** Handles an exit request or retry without discarding an unfinished run. */
public interface ExitRunInputBoundary {
    /**
     * Freezes gameplay, persists unfinished progress, and presents success only when safe to
     * close. Repeated requests after success have no effect. Calls must be serialized.
     */
    void execute();
}
