package use_case.load_run;

import entity.RunProgress;
import java.util.Objects;
import java.util.Optional;

/** Loads and validates continuation data without mutating live gameplay or storage. */
public final class LoadRunInteractor implements LoadRunInputBoundary {
    private final LoadRunDataAccessInterface dataAccess;
    private final LoadRunOutputBoundary presenter;
    private final int maximumHealth;

    /**
     * Connects saved progress to its validation and result presentation.
     *
     * @param dataAccess non-null source of saved progress
     * @param presenter non-null recipient of each outcome
     * @param maximumHealth positive health limit of the current game configuration
     * @throws NullPointerException if a dependency is null
     * @throws IllegalArgumentException if maximumHealth is not positive
     */
    public LoadRunInteractor(LoadRunDataAccessInterface dataAccess,
                             LoadRunOutputBoundary presenter, int maximumHealth) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        if (maximumHealth < 1) {
            throw new IllegalArgumentException("Maximum health must be positive.");
        }
        this.maximumHealth = maximumHealth;
    }

    @Override
    public void execute(LoadRunInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("A load request is required.");
            return;
        }
        Optional<RunProgress> saved;
        try {
            saved = dataAccess.load();
        } catch (LoadRunException error) {
            presenter.prepareFailView(error.getMessage());
            return;
        }
        if (saved.isEmpty()) {
            presenter.prepareUnavailableView();
            return;
        }
        RunProgress progress = saved.get();
        if (progress.getHealth() == 0) {
            presenter.prepareFailView("A defeated run cannot be continued.");
            return;
        }
        if (progress.getHealth() > maximumHealth) {
            presenter.prepareFailView("Saved health exceeds the current maximum.");
            return;
        }
        presenter.prepareSuccessView(new LoadRunOutputData(progress.getRunId(),
                progress.getWaveNumber(), progress.getHealth(), progress.getElapsedMillis()));
    }
}
