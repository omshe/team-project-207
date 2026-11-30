package use_case.quit_game;

/** Application rules for quitting the game from the main menu. */
public class QuitGameInteractor implements QuitGameInputBoundary {
    private final QuitGameOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the quit is shown; must not be null
     */
    public QuitGameInteractor(QuitGameOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // Nothing is saved yet, so quitting only has to close the game.
        presenter.prepareSuccessView();
    }
}
