package use_case.retry_run;

import use_case.shared.RunSessionException;

/**
 * The game's active run, as Retry a Run needs it: whether it has ended, and swapping it for a
 * fresh one. Implementations keep their own threading rules; callers serialize these calls with
 * the other run lifecycle operations.
 */
public interface RetryRunSessionInterface {
    /**
     * Reports whether the active run has ended (the player has fallen). A run still being
     * played, or no run at all, has not ended.
     *
     * @return {@code true} only while an ended run is active
     * @throws RunSessionException if the active run cannot be inspected
     */
    boolean hasEndedRun() throws RunSessionException;

    /**
     * Prepares a fresh run (wave 1, full health, no time played and no enemies defeated) without
     * showing it or starting its clock. The active run is not touched. Preparing again replaces
     * the previous preparation.
     *
     * @throws RunSessionException if the fresh run cannot be prepared
     */
    void prepareFreshRun() throws RunSessionException;

    /**
     * Retires the ended active run and installs the prepared fresh run in its place, without
     * starting the fresh run's clock or simulation. The retired run's resources are released.
     *
     * @throws RunSessionException if no ended run is active or no fresh run was prepared; the
     *                             active run is then unchanged
     */
    void replaceEndedRun() throws RunSessionException;
}
