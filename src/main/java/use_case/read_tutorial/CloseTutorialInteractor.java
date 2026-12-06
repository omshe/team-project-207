package use_case.read_tutorial;

/** Application rules for leaving the tutorial and going back to the main menu. */
public class CloseTutorialInteractor implements CloseTutorialInputBoundary {
    private final CloseTutorialOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the return to the main menu is shown; must not be null
     */
    public CloseTutorialInteractor(CloseTutorialOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // The tutorial changed nothing, so the main menu comes back exactly as it was left.
        presenter.prepareSuccessView();
    }
}
