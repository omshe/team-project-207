package use_case.start_run;

/** Application rules for starting a run from the main menu. */
public class StartRunInteractor implements StartRunInputBoundary {
    private final StartRunOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param presenter where the started run is shown; must not be null
     */
    public StartRunInteractor(StartRunOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        // The arena, player and waves are built at startup, and the first wave arrives on the
        // arena's first update, so starting a run only has to show the arena.
        presenter.prepareSuccessView();
    }
}
