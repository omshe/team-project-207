package use_case.shared;

import entity.Player;
import entity.RunTimer;
import java.util.Objects;

/** Applies active-time and defeat rules to one run's timer at simulation boundaries. */
public final class RunTimingInteractor implements RunTimingInputBoundary {
    private final Player player;
    private final RunTimer timer;
    private final MonotonicTimeSource clock;
    private final RunDefeatOutputBoundary defeat;
    private boolean defeatReported;

    /**
     * Connects timing to the authoritative player and an injectable clock.
     * Calls must be serialized with gameplay updates and progress capture.
     *
     * @param player non-null player whose defeat ends timing
     * @param timer non-null timer for this run
     * @param clock non-null monotonic time source
     * @throws NullPointerException if a dependency is null
     */
    public RunTimingInteractor(Player player, RunTimer timer, MonotonicTimeSource clock) {
        this(player, timer, clock, null);
    }

    /**
     * Connects timing and a single defeat notification to the authoritative player.
     *
     * @param player non-null player whose defeat ends timing
     * @param timer non-null run timer
     * @param clock non-null monotonic clock
     * @param defeat asynchronous defeat recipient, or null when cleanup is not installed
     * @throws NullPointerException if player, timer, or clock is null
     */
    public RunTimingInteractor(Player player, RunTimer timer, MonotonicTimeSource clock,
                               RunDefeatOutputBoundary defeat) {
        this.player = Objects.requireNonNull(player);
        this.timer = Objects.requireNonNull(timer);
        this.clock = Objects.requireNonNull(clock);
        this.defeat = defeat;
    }

    @Override
    public void resume() {
        long now = clock.nanoTime();
        if (player.isAlive()) {
            timer.resume(now);
        } else {
            finish(now);
        }
    }

    @Override
    public void pause() {
        timer.pause(clock.nanoTime());
    }

    @Override
    public void tick() {
        long now = clock.nanoTime();
        if (player.isAlive()) {
            timer.advance(now);
        } else {
            finish(now);
        }
    }

    private void finish(long now) {
        timer.finish(now);
        if (!defeatReported && defeat != null) {
            defeatReported = true;
            defeat.runDefeated();
        }
    }
}
