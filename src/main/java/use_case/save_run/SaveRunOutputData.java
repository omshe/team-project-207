package use_case.save_run;

/** Immutable values from a successful save, with no entity references. */
public final class SaveRunOutputData {
    private final String runId;
    private final int waveNumber;

    /**
     * Copies values already validated by the use case.
     *
     * @param runId non-blank identity of the saved run
     * @param waveNumber saved wave number, at least one
     */
    public SaveRunOutputData(String runId, int waveNumber) {
        this.runId = runId;
        this.waveNumber = waveNumber;
    }

    /**
     * Returns the non-blank identity of the saved run.
     *
     * @return non-blank identity of the saved run
     */
    public String getRunId() {
        return runId;
    }

    /**
     * Returns the saved wave number, at least one.
     *
     * @return saved wave number, at least one
     */
    public int getWaveNumber() {
        return waveNumber;
    }
}
