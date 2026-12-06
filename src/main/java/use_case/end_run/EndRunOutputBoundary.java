package use_case.end_run;

/** Receives the results of a run that has just ended. Implemented by the presenter. */
public interface EndRunOutputBoundary {
    /**
     * Shows that the run has ended: the arena stops and the death screen appears with the
     * results. Called once per run, on the thread running the game's ticks. Implementations
     * prepare the display and must not change the game.
     *
     * @param outputData the run's final results; never null
     */
    void prepareSuccessView(EndRunOutputData outputData);
}
