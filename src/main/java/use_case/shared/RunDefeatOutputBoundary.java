package use_case.shared;

/** Receives the first defeat transition of a timed run. */
public interface RunDefeatOutputBoundary {
    /**
     * Schedules unfinished-save cleanup without blocking the simulation thread.
     * Called at most once per run, after its timer has stopped.
     */
    void runDefeated();
}
