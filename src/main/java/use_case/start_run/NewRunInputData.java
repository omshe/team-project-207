package use_case.start_run;

/** Records whether the player explicitly confirmed replacing unfinished progress. */
public final class NewRunInputData {
    private final boolean replacementConfirmed;

    /**
     * Captures the player's replacement choice.
     *
     * @param replacementConfirmed true only for an explicit confirmation
     */
    public NewRunInputData(boolean replacementConfirmed) {
        this.replacementConfirmed = replacementConfirmed;
    }

    /**
     * Reports the player's confirmation.
     *
     * @return true when replacement was confirmed
     */
    public boolean isReplacementConfirmed() {
        return replacementConfirmed;
    }
}
