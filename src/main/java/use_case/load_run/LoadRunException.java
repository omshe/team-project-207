package use_case.load_run;

/** Reports an expected failure to load progress without exposing storage APIs. */
public final class LoadRunException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a failure with a user-readable explanation.
     *
     * @param message non-blank explanation of the failure
     */
    public LoadRunException(String message) {
        super(message);
    }

    /**
     * Creates a failure while retaining its underlying cause for diagnostics.
     *
     * @param message non-blank explanation of the failure
     * @param cause underlying failure, or null when unavailable
     */
    public LoadRunException(String message, Throwable cause) {
        super(message, cause);
    }
}
