package use_case.start_run;

/** Starts a run when the player chooses Play on the main menu. */
public interface StartRunInputBoundary {
    /**
     * Requests a new run. A persistence-aware implementation may ask for replacement consent
     * or report failure before gameplay starts. Completion may be asynchronous; results go
     * through output boundaries rather than returning to the caller.
     */
    void execute();
}
