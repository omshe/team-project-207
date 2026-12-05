package use_case.save_run;

/** Reports an expected failure to save progress without exposing storage APIs. */
public final class SaveRunException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a failure with a user-readable explanation.
     *
     * @param message non-blank explanation of the failure
     */
    public SaveRunException(String message) {
        super(message);
    }

    /**
     * Creates a failure while retaining its underlying cause for diagnostics.
     *
     * @param message non-blank explanation of the failure
     * @param cause underlying failure, or null when unavailable
     */
    public SaveRunException(String message, Throwable cause) {
        super(message, cause);
    }
}
