package use_case.save_run;

import java.util.Objects;
import use_case.shared.RunStorageException;
import use_case.shared.SavedRunRemovalInterface;

/** Invalidates unfinished progress when a run has ended in defeat. */
public final class DefeatCleanupInteractor implements DefeatCleanupInputBoundary {
    private final SavedRunRemovalInterface storage;
    private final DefeatCleanupOutputBoundary presenter;

    /**
     * Connects defeat cleanup to unfinished-save removal and error presentation.
     *
     * @param storage non-null removal boundary
     * @param presenter non-null outcome recipient
     * @throws NullPointerException if a dependency is null
     */
    public DefeatCleanupInteractor(SavedRunRemovalInterface storage,
                                   DefeatCleanupOutputBoundary presenter) {
        this.storage = Objects.requireNonNull(storage);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute() {
        try {
            storage.clear();
            presenter.prepareSuccessView();
        } catch (RunStorageException error) {
            presenter.prepareFailView(error.getMessage());
        }
    }
}
