package interface_adapter.game_over;

/** What the death screen shows about retrying: whether it is under way, and any message. */
public final class RetryRunState {
    /** The state before Retry is chosen, and again after a fresh run starts. */
    public static final RetryRunState IDLE = new RetryRunState(false, "", false);

    private final boolean working;
    private final String message;
    private final boolean error;

    /**
     * Creates the state.
     *
     * @param working whether a fresh run is being prepared, so the choices should wait
     * @param message the status line to show; empty for none
     * @param error   whether the status line reports a failure
     */
    public RetryRunState(boolean working, String message, boolean error) {
        this.working = working;
        this.message = message;
        this.error = error;
    }

    /**
     * Returns whether a fresh run is being prepared.
     *
     * @return {@code true} from the moment Retry is chosen until its outcome is known
     */
    public boolean isWorking() {
        return working;
    }

    /**
     * Returns the status line.
     *
     * @return the message to show; empty for none, never null
     */
    public String getMessage() {
        return message;
    }

    /**
     * Returns whether the status line reports a failure.
     *
     * @return {@code true} if the last retry failed
     */
    public boolean isError() {
        return error;
    }
}
