package use_case.save_run_card;

/** Reports that a run card could not be generated or saved, with a reason a player can read. */
public class RunCardException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message why the card could not be generated or saved, as a short sentence
     */
    public RunCardException(String message) {
        super(message);
    }

    /**
     * Creates the exception with the lower-level error that caused it.
     *
     * @param message why the card could not be generated or saved, as a short sentence
     * @param cause   the error that caused it
     */
    public RunCardException(String message, Throwable cause) {
        super(message, cause);
    }
}
