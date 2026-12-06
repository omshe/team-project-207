package use_case.pause_game;

/** Pauses a run in progress when the player asks to. */
public interface PauseGameInputBoundary {
    /**
     * Pauses the run. Callers may expect the output boundary's success view to be prepared
     * exactly once before this returns; nothing is returned to the caller.
     */
    void execute();
}
