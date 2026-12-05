package use_case.save_run;

import entity.RunProgress;
import java.util.Objects;
import java.util.Optional;

/** Validates a current-run snapshot and saves it through the storage boundary. */
public final class SaveRunInteractor implements SaveRunInputBoundary {
    private final SaveRunProgressAccessInterface progressAccess;
    private final SaveRunDataAccessInterface dataAccess;
    private final SaveRunOutputBoundary presenter;
    private final int maximumHealth;

    /**
     * Connects consistent run snapshots, storage, and result presentation.
     *
     * @param progressAccess non-null source of current run progress
     * @param dataAccess non-null storage for the single unfinished run
     * @param presenter non-null recipient of each outcome
     * @param maximumHealth positive health limit of the current game configuration
     * @throws NullPointerException if a dependency is null
     * @throws IllegalArgumentException if maximumHealth is not positive
     */
    public SaveRunInteractor(SaveRunProgressAccessInterface progressAccess,
                             SaveRunDataAccessInterface dataAccess,
                             SaveRunOutputBoundary presenter, int maximumHealth) {
        this.progressAccess = Objects.requireNonNull(progressAccess);
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        if (maximumHealth < 1) {
            throw new IllegalArgumentException("Maximum health must be positive.");
        }
        this.maximumHealth = maximumHealth;
    }

    @Override
    public void execute(SaveRunInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("A save request is required.");
            return;
        }
        Optional<RunProgress> current = progressAccess.getCurrentProgress();
        if (current.isEmpty()) {
            presenter.prepareFailView("No unfinished run is active.");
            return;
        }
        RunProgress progress = current.get();
        if (progress.getHealth() == 0) {
            presenter.prepareFailView("A defeated run cannot be saved for continuation.");
            return;
        }
        if (progress.getHealth() > maximumHealth) {
            presenter.prepareFailView("Run health exceeds the current maximum.");
            return;
        }
        try {
            dataAccess.save(progress);
        } catch (SaveRunException error) {
            presenter.prepareFailView(error.getMessage());
            return;
        }
        presenter.prepareSuccessView(new SaveRunOutputData(
                progress.getRunId(), progress.getWaveNumber()));
    }
}
