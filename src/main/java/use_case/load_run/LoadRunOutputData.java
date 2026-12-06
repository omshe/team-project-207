package use_case.load_run;

/** Immutable values from a successful load, with no entity references. */
public final class LoadRunOutputData {
    private final String runId;
    private final int waveNumber;
    private final int health;
    private final long elapsedMillis;

    /**
     * Copies values already validated by the use case.
     *
     * @param runId non-blank identity of the saved run
     * @param waveNumber wave to restart, at least one
     * @param health validated positive remaining health
     * @param elapsedMillis non-negative active playtime in milliseconds
     */
    public LoadRunOutputData(String runId, int waveNumber, int health, long elapsedMillis) {
        this.runId = runId;
        this.waveNumber = waveNumber;
        this.health = health;
        this.elapsedMillis = elapsedMillis;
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
     * Returns the wave to restart, at least one.
     *
     * @return wave to restart, at least one
     */
    public int getWaveNumber() {
        return waveNumber;
    }

    /**
     * Returns the validated positive remaining health.
     *
     * @return validated positive remaining health
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the non-negative active playtime in milliseconds.
     *
     * @return non-negative active playtime in milliseconds
     */
    public long getElapsedMillis() {
        return elapsedMillis;
    }
}
