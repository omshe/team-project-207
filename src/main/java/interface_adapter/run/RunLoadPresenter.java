package interface_adapter.run;

import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.Executor;
import use_case.load_run.LoadRunOutputBoundary;
import use_case.load_run.LoadRunOutputData;

/** Publishes load feedback on the UI thread, optionally showing the restored arena. */
public final class RunLoadPresenter implements LoadRunOutputBoundary {
    private final LoadRunPresenter display;
    private final RunMenuViewModel model;
    private final ScreenViewModel screens;
    private final Executor ui;
    private final boolean showArena;

    /**
     * Connects load feedback to formatted saved values and optional navigation.
     *
     * @param display saved-progress formatter
     * @param model persistence prompts
     * @param screens screen navigation state
     * @param ui ordered UI executor
     * @param showArena true only for successful activation, false for availability checks
     */
    public RunLoadPresenter(LoadRunPresenter display, RunMenuViewModel model,
                            ScreenViewModel screens, Executor ui, boolean showArena) {
        this.display = display;
        this.model = model;
        this.screens = screens;
        this.ui = ui;
        this.showArena = showArena;
    }

    @Override
    public void prepareSuccessView(LoadRunOutputData outputData) {
        ui.execute(() -> {
            model.setState(new RunMenuState("", false, false));
            display.prepareSuccessView(outputData);
            if (showArena) {
                screens.setActiveScreen(Screen.GAME);
            }
        });
    }

    @Override
    public void prepareUnavailableView() {
        ui.execute(() -> {
            model.setState(new RunMenuState("", false, false));
            display.prepareUnavailableView();
        });
    }

    @Override
    public void prepareFailView(String message) {
        ui.execute(() -> {
            model.setState(new RunMenuState("", false, false));
            display.prepareFailView(message);
        });
    }
}
