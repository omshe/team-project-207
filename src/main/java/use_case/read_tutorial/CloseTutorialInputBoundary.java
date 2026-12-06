package use_case.read_tutorial;

/** Leaves the tutorial when the player chooses Back or presses Escape. */
public interface CloseTutorialInputBoundary {
    /**
     * Closes the tutorial. Callers may expect the output boundary's success view to be prepared
     * exactly once before this returns; nothing is returned to the caller, and no run or saved
     * progress changes.
     */
    void execute();
}
