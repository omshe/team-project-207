package entity;

import java.time.Duration;

/**
 * The final results of a finished run: how many enemies were defeated, how many waves were
 * cleared and how long the player survived, plus the score worked out from them. Immutable, so
 * the results cannot change while they are shown or saved.
 *
 * <p>The score is 10 points for each enemy defeated plus 100 points for each wave cleared.
 */
public final class RunSummary {
    /** Points earned for each enemy defeated. */
    public static final int POINTS_PER_ENEMY = 10;
    /** Points earned for each wave cleared. */
    public static final int POINTS_PER_WAVE = 100;

    private final int enemiesDefeated;
    private final int wavesCleared;
    private final Duration timeSurvived;

    /**
     * Creates the results of a finished run.
     *
     * @param enemiesDefeated how many enemies the player defeated; must not be negative
     * @param wavesCleared    how many waves had all of their enemies defeated; must not be
     *                        negative
     * @param timeSurvived    how long the player was in the arena before falling; must not be
     *                        null or negative
     * @throws IllegalArgumentException if a count is negative, or the time is null or negative
     */
    public RunSummary(int enemiesDefeated, int wavesCleared, Duration timeSurvived) {
        if (enemiesDefeated < 0) {
            throw new IllegalArgumentException("Enemies defeated must not be negative, got "
                    + enemiesDefeated);
        }
        if (wavesCleared < 0) {
            throw new IllegalArgumentException("Waves cleared must not be negative, got "
                    + wavesCleared);
        }
        if (timeSurvived == null || timeSurvived.isNegative()) {
            throw new IllegalArgumentException("Time survived must be zero or more, got "
                    + timeSurvived);
        }
        this.enemiesDefeated = enemiesDefeated;
        this.wavesCleared = wavesCleared;
        this.timeSurvived = timeSurvived;
    }

    /**
     * Returns how many enemies the player defeated.
     *
     * @return the count, never negative
     */
    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    /**
     * Returns how many waves had all of their enemies defeated.
     *
     * @return the count, never negative
     */
    public int getWavesCleared() {
        return wavesCleared;
    }

    /**
     * Returns how long the player was in the arena before falling.
     *
     * @return the time, never null or negative
     */
    public Duration getTimeSurvived() {
        return timeSurvived;
    }

    /**
     * Returns the run's score: {@link #POINTS_PER_ENEMY} for each enemy defeated plus
     * {@link #POINTS_PER_WAVE} for each wave cleared.
     *
     * @return the score, never negative
     */
    public long getScore() {
        return (long) enemiesDefeated * POINTS_PER_ENEMY + (long) wavesCleared * POINTS_PER_WAVE;
    }
}
