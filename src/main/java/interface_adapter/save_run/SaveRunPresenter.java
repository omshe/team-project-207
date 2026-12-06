package interface_adapter.save_run;

import java.util.Objects;
import use_case.save_run.SaveRunOutputBoundary;
import use_case.save_run.SaveRunOutputData;

/** Formats save outcomes and publishes them to the save view model. */
public final class SaveRunPresenter implements SaveRunOutputBoundary {
    private final SaveRunViewModel viewModel;

    /**
     * Connects save outcomes to display state.
     *
     * @param viewModel non-null storage for the latest save outcome
     * @throws NullPointerException if viewModel is null
     */
    public SaveRunPresenter(SaveRunViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(SaveRunOutputData outputData) {
        viewModel.setState(new SaveRunState(true,
                "Saved wave " + outputData.getWaveNumber() + "."));
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String message) {
        viewModel.setState(new SaveRunState(false, "Unable to save progress: " + message));
        viewModel.firePropertyChanged();
    }
}
