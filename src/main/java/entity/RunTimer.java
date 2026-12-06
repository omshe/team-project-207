package entity;

/** Accumulates active elapsed time from supplied monotonic timestamps for one run. */
public final class RunTimer {
    private static final long NANOS_PER_MILLI = 1_000_000;

    private long elapsedMillis;
    private long remainingNanos;
    private long lastNanos;
    private boolean started;
    private boolean running;
    private boolean finished;

    /**
     * Creates a stopped timer retaining previously accumulated time.
     *
     * @param elapsedMillis non-negative active time from a save, or zero for a new run
     * @throws IllegalArgumentException if elapsedMillis is negative
     */
    public RunTimer(long elapsedMillis) {
        if (elapsedMillis < 0) {
            throw new IllegalArgumentException("Elapsed time must not be negative.");
        }
        this.elapsedMillis = elapsedMillis;
    }

    /**
     * Starts or resumes timing; repeated calls while running or after finishing have no effect.
     *
     * @param nowNanos monotonic timestamp with an arbitrary, possibly negative origin
     */
    public void resume(long nowNanos) {
        if (!running && !finished) {
            started = true;
            running = true;
            lastNanos = nowNanos;
        }
    }

    /**
     * Accumulates actual active time up to this timestamp, retaining submillisecond fractions.
     * Stopped timers do not accumulate time. Totals saturate at Long.MAX_VALUE milliseconds.
     *
     * @param nowNanos timestamp no earlier than the last active sample; nanoTime wrap is supported
     * @throws IllegalArgumentException if the clock moves backward within an active interval
     */
    public void advance(long nowNanos) {
        if (!running) {
            return;
        }
        long difference = nowNanos - lastNanos;
        if (difference < 0) {
            throw new IllegalArgumentException("Run time must advance monotonically.");
        }
        long fractional = remainingNanos + difference % NANOS_PER_MILLI;
        long addedMillis = difference / NANOS_PER_MILLI + fractional / NANOS_PER_MILLI;
        if (addedMillis > Long.MAX_VALUE - elapsedMillis) {
            elapsedMillis = Long.MAX_VALUE;
            remainingNanos = 0;
        } else {
            elapsedMillis += addedMillis;
            remainingNanos = fractional % NANOS_PER_MILLI;
        }
        lastNanos = nowNanos;
    }

    /**
     * Accumulates through the pause boundary and stops timing until resumed.
     *
     * @param nowNanos current monotonic timestamp
     * @throws IllegalArgumentException if the clock moves backward while running
     */
    public void pause(long nowNanos) {
        advance(nowNanos);
        running = false;
    }

    /**
     * Freezes the final total permanently; subsequent resume requests cannot restart it.
     *
     * @param nowNanos current monotonic timestamp
     * @throws IllegalArgumentException if the clock moves backward while running
     */
    public void finish(long nowNanos) {
        pause(nowNanos);
        finished = true;
    }

    /**
     * Reports whether gameplay has started, including a run that is now paused or finished.
     *
     * @return true after the first successful resume
     */
    public boolean hasStarted() {
        return started;
    }

    /**
     * Returns active time accumulated through the last sample or pause boundary.
     *
     * @return non-negative elapsed milliseconds, excluding stopped intervals
     */
    public long getElapsedMillis() {
        return elapsedMillis;
    }
}
