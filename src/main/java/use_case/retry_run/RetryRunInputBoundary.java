package use_case.retry_run;

/** Starts a fresh run in place of one that has just ended in defeat. */
public interface RetryRunInputBoundary {
    /**
     * Replaces the ended run with a fresh one and presents one final outcome: the new arena on
     * success, or an explanation with the ended run left showing. Calls must be serialized
     * with the other run lifecycle operations (saving, loading, exiting).
     */
    void execute();
}
