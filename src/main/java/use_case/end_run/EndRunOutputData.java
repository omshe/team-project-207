package use_case.end_run;

import java.time.Duration;

/** The final results of a run that has just ended, as numbers ready to be formatted. */
public final class EndRunOutputData {
    private final long score;
    private final int enemiesDefeated;
    private final int wavesCleared;
    private final Duration timeSurvived;

    /**
     * Creates the output data.
     *
     * @param score           the run's score; never negative
     * @param enemiesDefeated how many enemies were defeated; never negative
     * @param wavesCleared    how many waves were cleared; never negative
     * @param timeSurvived    how long the player survived; never null or negative
     */
    public EndRunOutputData(long score, int enemiesDefeated, int wavesCleared,
                            Duration timeSurvived) {
        this.score = score;
        this.enemiesDefeated = enemiesDefeated;
        this.wavesCleared = wavesCleared;
        this.timeSurvived = timeSurvived;
    }

    /**
     * Returns the run's score.
     *
     * @return the score, never negative
     */
    public long getScore() {
        return score;
    }

    /**
     * Returns how many enemies were defeated.
     *
     * @return the count, never negative
     */
    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    /**
     * Returns how many waves were cleared.
     *
     * @return the count, never negative
     */
    public int getWavesCleared() {
        return wavesCleared;
    }

    /**
     * Returns how long the player survived.
     *
     * @return the time, never null or negative
     */
    public Duration getTimeSurvived() {
        return timeSurvived;
    }
}
