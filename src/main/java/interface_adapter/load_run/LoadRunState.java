package interface_adapter.load_run;

/** Immutable Continue availability and display values for saved progress. */
public final class LoadRunState {
    private final boolean available;
    private final int waveNumber;
    private final int health;
    private final String elapsedTime;
    private final String message;
    private final boolean failed;

    /** Creates an unavailable state with no saved values or message. */
    public LoadRunState() {
        this(false, 0, 0, "", "");
    }

    /**
     * Stores display-ready continuation values.
     *
     * @param available whether validated unfinished progress is available
     * @param waveNumber saved wave number, or zero when unavailable
     * @param health saved health, or zero when unavailable
     * @param elapsedTime formatted active time, or empty when unavailable
     * @param message non-null availability or error message, empty on success
     */
    public LoadRunState(boolean available, int waveNumber, int health,
                        String elapsedTime, String message) {
        this(available, waveNumber, health, elapsedTime, message, false);
    }

    /**
     * Stores display-ready continuation values, saying whether checking the save failed.
     *
     * @param available whether validated unfinished progress is available
     * @param waveNumber saved wave number, or zero when unavailable
     * @param health saved health, or zero when unavailable
     * @param elapsedTime formatted active time, or empty when unavailable
     * @param message non-null availability or error message, empty on success
     * @param failed whether saved progress exists but could not be loaded, so checking again
     *               may help; false when there is simply no unfinished run
     */
    public LoadRunState(boolean available, int waveNumber, int health,
                        String elapsedTime, String message, boolean failed) {
        this.available = available;
        this.waveNumber = waveNumber;
        this.health = health;
        this.elapsedTime = elapsedTime;
        this.message = message;
        this.failed = failed;
    }

    /**
     * Reports whether validated progress is available for continuation.
     *
     * @return true only after a successful load
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * Returns the saved wave number for display.
     *
     * @return wave number, or zero when unavailable
     */
    public int getWaveNumber() {
        return waveNumber;
    }

    /**
     * Returns the saved health for display.
     *
     * @return health, or zero when unavailable
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns active time formatted as hours, minutes, and seconds.
     *
     * @return formatted time, or empty when unavailable
     */
    public String getElapsedTime() {
        return elapsedTime;
    }

    /**
     * Returns the current availability or error message.
     *
     * @return display-ready message, empty initially or on success
     */
    public String getMessage() {
        return message;
    }

    /**
     * Reports whether saved progress exists but could not be loaded.
     *
     * @return true after a failed load, false when progress loaded or no run was saved
     */
    public boolean isFailed() {
        return failed;
    }
}
