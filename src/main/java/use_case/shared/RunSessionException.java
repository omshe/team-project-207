package use_case.shared;

/** Reports an expected failure to prepare or freeze a gameplay session. */
public final class RunSessionException extends Exception {
    /**
     * Describes the failed session operation.
     *
     * @param message player-facing explanation
     * @param cause underlying failure
     */
    public RunSessionException(String message, Throwable cause) {
        super(message, cause);
    }
}
