package interface_adapter.run;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.Executor;
import use_case.start_run.NewRunOutputBoundary;

/** Presents new-run confirmation and startup outcomes on the UI executor. */
public final class NewRunPresenter implements NewRunOutputBoundary {
    private final RunMenuViewModel model;
    private final ScreenViewModel screens;
    private final Executor ui;

    /**
     * Connects startup outcomes to menu prompts and navigation.
     *
     * @param model persistence display state
     * @param screens screen navigation state
     * @param ui ordered UI executor
     */
    public NewRunPresenter(RunMenuViewModel model, ScreenViewModel screens, Executor ui) {
        this.model = model;
        this.screens = screens;
        this.ui = ui;
    }

    @Override
    public void prepareWorkingView() {
        ui.execute(() -> model.setState(new RunMenuState("Preparing new run...", false, false)));
    }

    @Override
    public void prepareConfirmationView() {
        ui.execute(() -> model.setState(new RunMenuState(
                "Replace the saved run? Its unfinished progress will be lost.", true, false)));
    }

    @Override
    public void prepareSuccessView() {
        ui.execute(() -> {
            model.setState(new RunMenuState("", false, false));
            screens.setActiveScreen(Screen.GAME);
        });
    }

    @Override
    public void prepareFailView(String message) {
        ui.execute(() -> model.setState(new RunMenuState(
                "Unable to start a new run: " + message, false, false)));
    }
}
