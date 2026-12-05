package use_case.shared;

/** Accepts timing notifications supporting save/continue without exposing entities to the loop. */
public interface RunTimingInputBoundary {
    /** Starts or resumes active timing; defeated runs remain permanently stopped. */
    void resume();

    /** Captures time through the pause boundary after any in-progress tick has finished. */
    void pause();

    /** Samples elapsed time after a complete tick and freezes it on player defeat. */
    void tick();
}
