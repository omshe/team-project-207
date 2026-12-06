package interface_adapter.game_over;

/** The finished run's results as text ready to show on the death screen. Immutable. */
public final class RunResultsState {
    /** The state before any run has ended: every value is a dash. */
    public static final RunResultsState NONE = new RunResultsState("-", "-", "-", "-");

    private final String score;
    private final String enemiesDefeated;
    private final String timeSurvived;
    private final String wavesCleared;

    /**
     * Creates the state.
     *
     * @param score           the score, for example {@code "1,230"}
     * @param enemiesDefeated how many enemies were defeated, for example {@code "27"}
     * @param timeSurvived    how long the player survived, for example {@code "3m 42s"}
     * @param wavesCleared    how many waves were cleared, for example {@code "5"}
     */
    public RunResultsState(String score, String enemiesDefeated, String timeSurvived,
                           String wavesCleared) {
        this.score = score;
        this.enemiesDefeated = enemiesDefeated;
        this.timeSurvived = timeSurvived;
        this.wavesCleared = wavesCleared;
    }

    /**
     * Returns the score text.
     *
     * @return the score, ready to show
     */
    public String getScore() {
        return score;
    }

    /**
     * Returns the enemies-defeated text.
     *
     * @return the count, ready to show
     */
    public String getEnemiesDefeated() {
        return enemiesDefeated;
    }

    /**
     * Returns the time-survived text.
     *
     * @return the time, ready to show
     */
    public String getTimeSurvived() {
        return timeSurvived;
    }

    /**
     * Returns the waves-cleared text.
     *
     * @return the count, ready to show
     */
    public String getWavesCleared() {
        return wavesCleared;
    }
}
