package use_case.save_run_card;

import entity.RunSummary;

/** What the Save Run Card use case needs from storage: the finished run's results. */
public interface SaveRunCardDataAccessInterface {
    /**
     * Returns the results of the run that has ended. The same object is returned every time
     * for the same run, so it can identify which run a generated card belongs to.
     *
     * @return the finished run's results, or {@code null} while no run has ended
     */
    RunSummary getFinishedRun();
}
