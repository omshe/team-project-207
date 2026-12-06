package use_case.load_run;

/** Receives validated continuation data, absence of a save, or a loading failure. */
public interface LoadRunOutputBoundary {
    /**
     * Publishes validated progress for continuation without granting healing or advancing waves.
     * This result alone does not activate gameplay or spawn enemies.
     *
     * @param outputData non-null values of a living run compatible with current health limits
     */
    void prepareSuccessView(LoadRunOutputData outputData);

    /** Reports no saved run and clears any previously advertised Continue availability. */
    void prepareUnavailableView();

    /**
     * Reports an error and clears any previously advertised Continue availability.
     * No live gameplay or saved progress changes.
     *
     * @param message non-blank explanation of why saved progress cannot be continued
     */
    void prepareFailView(String message);
}
