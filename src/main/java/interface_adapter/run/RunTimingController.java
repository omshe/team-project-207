package interface_adapter.run;

import java.util.Objects;
import use_case.shared.RunTimingInputBoundary;

/** Forwards simulation timing notifications without deciding gameplay rules. */
public final class RunTimingController {
    private final RunTimingInputBoundary timing;

    /**
     * Connects simulation scheduling to timing rules.
     *
     * @param timing non-null timing input boundary
     * @throws NullPointerException if timing is null
     */
    public RunTimingController(RunTimingInputBoundary timing) {
        this.timing = Objects.requireNonNull(timing);
    }

    /** Notifies the timing rules that gameplay is starting or resuming. */
    public void resume() {
        timing.resume();
    }

    /** Notifies the timing rules that gameplay has stopped between ticks. */
    public void pause() {
        timing.pause();
    }

    /** Notifies the timing rules that a full gameplay tick has completed. */
    public void tick() {
        timing.tick();
    }
}
