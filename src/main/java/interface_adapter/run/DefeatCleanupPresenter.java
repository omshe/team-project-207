package interface_adapter.run;

import java.util.concurrent.Executor;
import use_case.save_run.DefeatCleanupOutputBoundary;

/** Displays cleanup failures separately from the game's existing defeat presentation. */
public final class DefeatCleanupPresenter implements DefeatCleanupOutputBoundary {
    private final RunMenuViewModel model;
    private final Executor ui;

    /**
     * Connects defeat cleanup feedback to its display state.
     *
     * @param model persistence display state
     * @param ui ordered UI executor
     */
    public DefeatCleanupPresenter(RunMenuViewModel model, Executor ui) {
        this.model = model;
        this.ui = ui;
    }

    @Override
    public void prepareSuccessView() {
        ui.execute(() -> model.setCleanupMessage(""));
    }

    @Override
    public void prepareFailView(String message) {
        ui.execute(() -> model.setCleanupMessage("Old save not cleared: " + message));
    }
}
