package use_case.end_run;

/** Runs once per tick of a run in progress, to end the run when the player falls. */
public interface EndRunInputBoundary {
    /**
     * Handles one tick. While the player is alive nothing happens. On the first tick the player
     * is no longer alive, the run ends with its final results and the output boundary's success
     * view is prepared, exactly once per run. Once the run has ended, later calls do nothing.
     * Nothing is returned to the caller.
     *
     * <p>The time survived is read from the run's active-time clock, so callers should let that
     * clock count the tick first.
     */
    void execute();
}
