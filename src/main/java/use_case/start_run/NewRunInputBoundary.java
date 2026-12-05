package use_case.start_run;

/** Handles starting a fresh run with protection for existing progress. */
public interface NewRunInputBoundary {
    /**
     * Checks replacement consent, prepares a new session, and presents one final outcome.
     * Calls must be serialized with other run lifecycle operations.
     *
     * @param inputData explicit replacement choice, or null to report an invalid request
     */
    void execute(NewRunInputData inputData);
}
