package use_case.read_tutorial;

/** Opens the tutorial when the player chooses Tutorial on the main menu. */
public interface OpenTutorialInputBoundary {
    /**
     * Opens the tutorial. Callers may expect the output boundary's success view to be prepared
     * exactly once before this returns; nothing is returned to the caller, and no run or saved
     * progress changes.
     */
    void execute();
}
