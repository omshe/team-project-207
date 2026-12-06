package use_case.read_tutorial;

/** Application rules for opening the tutorial from the main menu. */
public class OpenTutorialInteractor implements OpenTutorialInputBoundary {
    private final OpenTutorialOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the open tutorial is shown; must not be null
     */
    public OpenTutorialInteractor(OpenTutorialOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // Reading the tutorial starts no run and touches no saved progress, so opening it only
        // has to be shown.
        presenter.prepareSuccessView();
    }
}
