package interface_adapter.load_run;

import java.util.Locale;
import java.util.Objects;
import use_case.load_run.LoadRunOutputBoundary;
import use_case.load_run.LoadRunOutputData;

/** Formats saved progress and publishes Continue availability to the load view model. */
public final class LoadRunPresenter implements LoadRunOutputBoundary {
    private static final long MILLIS_PER_SECOND = 1000;
    private static final long SECONDS_PER_MINUTE = 60;
    private static final long MINUTES_PER_HOUR = 60;
    private static final long SECONDS_PER_HOUR = SECONDS_PER_MINUTE * MINUTES_PER_HOUR;

    private final LoadRunViewModel viewModel;

    /**
     * Connects load outcomes to display state.
     *
     * @param viewModel non-null storage for the latest load outcome
     * @throws NullPointerException if viewModel is null
     */
    public LoadRunPresenter(LoadRunViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(LoadRunOutputData outputData) {
        long seconds = outputData.getElapsedMillis() / MILLIS_PER_SECOND;
        String elapsedTime = String.format(Locale.ROOT, "%d:%02d:%02d",
                seconds / SECONDS_PER_HOUR,
                seconds / SECONDS_PER_MINUTE % MINUTES_PER_HOUR,
                seconds % SECONDS_PER_MINUTE);
        viewModel.setState(new LoadRunState(true, outputData.getWaveNumber(),
                outputData.getHealth(), elapsedTime, ""));
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareUnavailableView() {
        viewModel.setState(new LoadRunState(false, 0, 0, "",
                "No unfinished run is available."));
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String message) {
        viewModel.setState(new LoadRunState(false, 0, 0, "",
                "Unable to load progress: " + message, true));
        viewModel.firePropertyChanged();
    }
}
