package interface_adapter.tutorial;

import use_case.read_tutorial.CloseTutorialInputBoundary;

/** Turns the tutorial's Back choice (and Escape) into a use-case request. */
public class TutorialController {
    private final CloseTutorialInputBoundary closeTutorial;

    /**
     * Creates the controller.
     *
     * @param closeTutorial the use case Back runs; must not be null
     */
    public TutorialController(CloseTutorialInputBoundary closeTutorial) {
        this.closeTutorial = closeTutorial;
    }

    /** Leaves the tutorial for the main menu, as when the player chooses Back. */
    public void back() {
        closeTutorial.execute();
    }
}
