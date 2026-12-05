package use_case.shared;

import entity.Player;
import entity.RunTimer;
import java.util.Objects;

/** Applies active-time and defeat rules to one run's timer at simulation boundaries. */
public final class RunTimingInteractor implements RunTimingInputBoundary {
    private final Player player;
    private final RunTimer timer;
    private final MonotonicTimeSource clock;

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
        this.player = Objects.requireNonNull(player);
        this.timer = Objects.requireNonNull(timer);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void resume() {
        long now = clock.nanoTime();
        if (player.isAlive()) {
            timer.resume(now);
        } else {
            timer.finish(now);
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
            timer.finish(now);
        }
    }
}
