package interface_adapter.save_run;

/** Immutable outcome and message for a request to save unfinished progress. */
public final class SaveRunState {
    private final boolean saved;
    private final String message;

    /** Creates an initial state without a successful save or a message. */
    public SaveRunState() {
        this(false, "");
    }

    /**
     * Stores a display-ready save outcome.
     *
     * @param saved whether the latest save succeeded
     * @param message non-null success or error message
     */
    public SaveRunState(boolean saved, String message) {
        this.saved = saved;
        this.message = message;
    }

    /**
     * Reports whether the latest request saved progress successfully.
     *
     * @return true only after a successful save
     */
    public boolean isSaved() {
        return saved;
    }

    /**
     * Returns the latest success or error message.
     *
     * @return display-ready message, empty before a request
     */
    public String getMessage() {
        return message;
    }
}
