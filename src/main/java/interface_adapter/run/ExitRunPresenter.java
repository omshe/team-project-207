package interface_adapter.run;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.Executor;
import use_case.save_run.ExitRunOutputBoundary;

/** Shows exit progress and retry feedback, requesting closure only after success. */
public final class ExitRunPresenter implements ExitRunOutputBoundary {
    private final RunMenuViewModel model;
    private final ScreenViewModel screens;
    private final Executor ui;

    /**
     * Connects exit outcomes to display state and window closure.
     *
     * @param model persistence prompts
     * @param screens screen navigation and close requests
     * @param ui ordered UI executor
     */
    public ExitRunPresenter(RunMenuViewModel model, ScreenViewModel screens, Executor ui) {
        this.model = model;
        this.screens = screens;
        this.ui = ui;
    }

    @Override
    public void prepareWorkingView() {
        ui.execute(() -> {
            model.setState(new RunMenuState("Saving before exit...", false, false));
            screens.setActiveScreen(Screen.PERSISTENCE);
        });
    }

    @Override
    public void prepareSuccessView() {
        ui.execute(() -> screens.requestClose());
    }

    @Override
    public void prepareFailView(String message) {
        ui.execute(() -> model.setState(new RunMenuState(
                "Unable to exit: " + message + " The game remains open.", false, true)));
    }
}
