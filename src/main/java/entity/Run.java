package entity;

/**
 * One run of the game, from the moment play starts until the player falls. Once the run ends it
 * keeps its final results.
 *
 * <p>Invariant: a run ends at most once, so its results stay fixed.
 */
public class Run {
    private RunSummary summary;

    /**
     * Ends the run with its final results.
     *
     * @param finalResults the results to keep; must not be null
     * @throws IllegalStateException    if the run has already ended
     * @throws IllegalArgumentException if {@code finalResults} is null
     */
    public void end(RunSummary finalResults) {
        if (finalResults == null) {
            throw new IllegalArgumentException("A run must end with its results");
        }
        if (isOver()) {
            throw new IllegalStateException("The run has already ended");
        }
        summary = finalResults;
    }

    /**
     * Returns whether the run has ended.
     *
     * @return {@code true} once {@link #end(RunSummary)} has been called
     */
    public boolean isOver() {
        return summary != null;
    }

    /**
     * Returns the run's final results.
     *
     * @return the results given to {@link #end(RunSummary)}, or {@code null} while the run is
     *     still going
     */
    public RunSummary getSummary() {
        return summary;
    }
}
