package entity;

/**
 * Immutable run identity, wave to restart, health, accumulated active playtime, and the
 * enemies defeated so far.
 */
public final class RunProgress {
    private final String runId;
    private final int waveNumber;
    private final int health;
    private final long elapsedMillis;
    private final int enemiesDefeated;

    /**
     * Captures run progress without positions, enemies, or temporary combat state.
     * Zero health represents defeat; it is not eligible for continuation.
     *
     * @param runId non-blank identity retained across saves of the same run
     * @param waveNumber wave to restart, at least one, including before the first spawn
     * @param health remaining health, at least zero
     * @param elapsedMillis accumulated active playtime in milliseconds, at least zero
     * @throws IllegalArgumentException if the identity is blank or a number is out of range
     */
    public RunProgress(String runId, int waveNumber, int health, long elapsedMillis) {
        this(runId, waveNumber, health, elapsedMillis, 0);
    }

    /**
     * Captures run progress together with the enemies defeated so far, so a continued run's
     * results cover the whole run.
     *
     * @param runId non-blank identity retained across saves of the same run
     * @param waveNumber wave to restart, at least one, including before the first spawn
     * @param health remaining health, at least zero
     * @param elapsedMillis accumulated active playtime in milliseconds, at least zero
     * @param enemiesDefeated enemies defeated so far over every wave, at least zero; includes
     *     any defeated on the wave that restarts, as its playtime is also kept
     * @throws IllegalArgumentException if the identity is blank or a number is out of range
     */
    public RunProgress(String runId, int waveNumber, int health, long elapsedMillis,
                       int enemiesDefeated) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("Run identity must not be blank.");
        }
        if (waveNumber < 1) {
            throw new IllegalArgumentException("Wave number must be at least one.");
        }
        if (health < 0) {
            throw new IllegalArgumentException("Health must not be negative.");
        }
        if (elapsedMillis < 0) {
            throw new IllegalArgumentException("Elapsed time must not be negative.");
        }
        if (enemiesDefeated < 0) {
            throw new IllegalArgumentException("Enemies defeated must not be negative.");
        }
        this.runId = runId;
        this.waveNumber = waveNumber;
        this.health = health;
        this.elapsedMillis = elapsedMillis;
        this.enemiesDefeated = enemiesDefeated;
    }

    /**
     * Returns the identity shared by every save of this run.
     *
     * @return non-blank run identity
     */
    public String getRunId() {
        return runId;
    }

    /**
     * Returns the wave that restarts when the run is continued.
     *
     * @return wave number, at least one
     */
    public int getWaveNumber() {
        return waveNumber;
    }

    /**
     * Returns remaining health, including zero for a defeated run.
     *
     * @return non-negative health
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns accumulated active playtime without rounding for display.
     *
     * @return non-negative elapsed milliseconds, excluding pauses and closed-app time
     */
    public long getElapsedMillis() {
        return elapsedMillis;
    }

    /**
     * Returns how many enemies had been defeated, over every wave, when the progress was saved.
     *
     * @return non-negative count; 0 for progress saved before this count was kept
     */
    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }
}
