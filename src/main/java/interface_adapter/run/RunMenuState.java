package interface_adapter.run;

/** Immutable display values for continuation, replacement confirmation, and exit errors. */
public final class RunMenuState {
    private final String message;
    private final boolean confirmation;
    private final boolean exitRetry;

    /**
     * Captures the current persistence prompt.
     *
     * @param message display-ready status or error
     * @param confirmation whether to show replacement confirmation
     * @param exitRetry whether to offer Retry save and exit
     */
    public RunMenuState(String message, boolean confirmation, boolean exitRetry) {
        this.message = message;
        this.confirmation = confirmation;
        this.exitRetry = exitRetry;
    }

    /**
     * Returns the current prompt.
     *
     * @return display-ready message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Reports whether replacement needs confirmation.
     *
     * @return true when confirmation controls should be shown
     */
    public boolean isConfirmation() {
        return confirmation;
    }

    /**
     * Reports whether an exit attempt can be retried.
     *
     * @return true after an exit failure
     */
    public boolean isExitRetry() {
        return exitRetry;
    }
}
