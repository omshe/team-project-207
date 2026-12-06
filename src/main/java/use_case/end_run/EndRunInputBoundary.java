package use_case.end_run;

/** Runs once per tick of a run in progress, to time the run and end it when the player falls. */
public interface EndRunInputBoundary {
    /**
     * Handles one tick. While the player is alive, the tick counts toward the time survived.
     * On the first tick the player is no longer alive, the run ends with its final results and
     * the output boundary's success view is prepared, exactly once per run. Once the run has
     * ended, later calls do nothing. Nothing is returned to the caller.
     */
    void execute();
}
