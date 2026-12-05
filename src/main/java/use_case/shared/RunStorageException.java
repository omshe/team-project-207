package use_case.shared;

/** Reports an expected failure to inspect or remove unfinished progress. */
public final class RunStorageException extends Exception {
    /**
     * Describes the failed storage operation.
     *
     * @param message player-facing explanation
     * @param cause underlying failure
     */
    public RunStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
