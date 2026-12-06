package use_case.shared;

/** Provides exclusive activation of a fully prepared gameplay session. */
public interface RunActivationInterface {
    /**
     * Reports whether this application already owns an active run, including a frozen run.
     *
     * @return true once a run has been activated
     */
    boolean hasActiveRun();

    /**
     * Installs the prepared run without starting its clock or simulation.
     * Preparation must have completed successfully; callers serialize lifecycle operations.
     *
     * @throws RunSessionException if activation fails, leaving the active session unchanged
     */
    void activate() throws RunSessionException;
}
