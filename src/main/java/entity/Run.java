package entity;

/**
 * One run of the game, from the moment play starts until the player falls. It counts the ticks
 * the player survives and, once the run ends, keeps its final results.
 *
 * <p>Invariant: a run ends at most once, and an ended run never counts more time, so its
 * results stay fixed.
 */
public class Run {
    private long ticksSurvived;
    private RunSummary summary;

    /**
     * Counts one more tick that the player survived.
     *
     * @throws IllegalStateException if the run has already ended
     */
    public void recordSurvivedTick() {
        if (isOver()) {
            throw new IllegalStateException("An ended run cannot count more time");
        }
        ticksSurvived = ticksSurvived + 1;
    }

    /**
     * Returns how many ticks the player has survived so far.
     *
     * @return the count, 0 for a new run; never negative
     */
    public long getTicksSurvived() {
        return ticksSurvived;
    }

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
