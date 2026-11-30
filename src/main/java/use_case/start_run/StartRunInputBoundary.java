package use_case.start_run;

/** Starts a run when the player chooses Play on the main menu. */
public interface StartRunInputBoundary {
    /**
     * Starts a run. Callers may expect the output boundary's success view to be prepared exactly
     * once before this returns; nothing is returned to the caller.
     */
    void execute();
}
