package use_case.load_run;

import entity.RunProgress;
import java.util.Objects;

/** Validates a save and prepares fresh gameplay before publishing continuation success. */
public final class ContinueRunInteractor implements LoadRunInputBoundary {
    private final LoadRunInputBoundary loader;

    /**
     * Connects save validation to restoration and presentation using the load-run boundaries.
     * A separate LoadRunInteractor can inspect availability without preparing a replacement.
     *
     * @param storage non-null saved-progress source
     * @param restoration non-null fresh-session preparation boundary
     * @param presenter non-null outcome recipient
     * @param maximumHealth positive configured health limit
     * @throws NullPointerException if a dependency is null
     * @throws IllegalArgumentException if maximumHealth is not positive
     */
    public ContinueRunInteractor(LoadRunDataAccessInterface storage,
                                 RunRestorationInterface restoration,
                                 LoadRunOutputBoundary presenter, int maximumHealth) {
        loader = new LoadRunInteractor(storage, new RestorationOutput(restoration, presenter),
                maximumHealth);
    }

    @Override
    public void execute(LoadRunInputData inputData) {
        loader.execute(inputData);
    }

    /** Restores validated values and forwards every final outcome to the output boundary. */
    private static final class RestorationOutput implements LoadRunOutputBoundary {
        private final RunRestorationInterface restoration;
        private final LoadRunOutputBoundary presenter;

        private RestorationOutput(RunRestorationInterface restoration,
                                  LoadRunOutputBoundary presenter) {
            this.restoration = Objects.requireNonNull(restoration);
            this.presenter = Objects.requireNonNull(presenter);
        }

        @Override
        public void prepareSuccessView(LoadRunOutputData outputData) {
            try {
                restoration.prepare(new RunProgress(outputData.getRunId(),
                        outputData.getWaveNumber(), outputData.getHealth(),
                        outputData.getElapsedMillis()));
            } catch (LoadRunException error) {
                presenter.prepareFailView(error.getMessage());
                return;
            }
            presenter.prepareSuccessView(outputData);
        }

        @Override
        public void prepareUnavailableView() {
            presenter.prepareUnavailableView();
        }

        @Override
        public void prepareFailView(String message) {
            presenter.prepareFailView(message);
        }
    }
}
