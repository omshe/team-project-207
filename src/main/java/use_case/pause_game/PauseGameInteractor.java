package use_case.pause_game;

/** Application rules for pausing a run. */
public class PauseGameInteractor implements PauseGameInputBoundary {
    private final PauseGameOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the paused run is shown; must not be null
     */
    public PauseGameInteractor(PauseGameOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // The run only advances while the arena is the active screen, so showing the pause menu
        // is what freezes it; no entity needs to change.
        presenter.prepareSuccessView();
    }
}
