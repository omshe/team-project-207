package use_case.resume_game;

/** Resumes a paused run when the player asks to. */
public interface ResumeGameInputBoundary {
    /**
     * Resumes the run. Callers may expect the output boundary's success view to be prepared
     * exactly once before this returns; nothing is returned to the caller.
     */
    void execute();
}
