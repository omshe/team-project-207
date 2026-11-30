package use_case.resume_game;

/** Application rules for resuming a paused run. */
public class ResumeGameInteractor implements ResumeGameInputBoundary {
    private final ResumeGameOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the resumed run is shown; must not be null
     */
    public ResumeGameInteractor(ResumeGameOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // Every entity kept its state while paused, so showing the arena again continues the run.
        presenter.prepareSuccessView();
    }
}
