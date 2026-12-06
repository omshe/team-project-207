package use_case.save_run_card;

/** Saves the finished run's card as a PNG at a destination the player chose. */
public interface SaveRunCardInputBoundary {
    /**
     * Generates (or reuses) the run card and saves it. The output boundary hears the outcome:
     * progress views while it works, then exactly one success or fail view. While one save is
     * in progress, another call returns at once without presenting anything. Nothing is
     * returned to the caller. This may block on the network and the disk, so call it away from
     * the user interface's thread.
     *
     * @param inputData where to save the card and the background to put on it; never null
     */
    void execute(SaveRunCardInputData inputData);
}
