package data_access;

import java.time.Duration;

/**
 * How long a run card render may take and how often its job is checked. These are the game's
 * own limits, not promises from the rendering service, so tune them after testing. Immutable.
 */
public final class RenderJobLimits {
    private final Duration requestTimeout;
    private final Duration deadline;
    private final Duration pollInterval;
    private final int maxPolls;

    /**
     * Creates the limits.
     *
     * @param requestTimeout the longest any one request may take, until the last byte of its
     *                       answer has arrived; must be positive
     * @param deadline       the longest a whole render may take, from submitting the card to
     *                       the last byte of the image; must be positive
     * @param pollInterval   the shortest wait between two checks of the same job; must be
     *                       positive
     * @param maxPolls       the most times one render checks its job; must be at least 1
     * @throws IllegalArgumentException if a duration is null, zero or negative, or
     *                                  {@code maxPolls} is less than 1
     */
    public RenderJobLimits(Duration requestTimeout, Duration deadline, Duration pollInterval,
                           int maxPolls) {
        this.requestTimeout = positive(requestTimeout, "request timeout");
        this.deadline = positive(deadline, "deadline");
        this.pollInterval = positive(pollInterval, "poll interval");
        if (maxPolls < 1) {
            throw new IllegalArgumentException("A render must check its job at least once");
        }
        this.maxPolls = maxPolls;
    }

    /**
     * Returns the longest any one request may take, until the last byte of its answer.
     *
     * @return a positive duration
     */
    public Duration getRequestTimeout() {
        return requestTimeout;
    }

    /**
     * Returns the longest a whole render may take.
     *
     * @return a positive duration
     */
    public Duration getDeadline() {
        return deadline;
    }

    /**
     * Returns the shortest wait between two checks of the same job.
     *
     * @return a positive duration
     */
    public Duration getPollInterval() {
        return pollInterval;
    }

    /**
     * Returns the most times one render checks its job.
     *
     * @return at least 1
     */
    public int getMaxPolls() {
        return maxPolls;
    }

    private static Duration positive(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("The " + name + " must be positive");
        }
        return duration;
    }
}
