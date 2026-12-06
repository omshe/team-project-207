package use_case.retry_run;

import java.util.Objects;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;
import use_case.shared.SavedRunRemovalInterface;

/**
 * Retry a Run: after the player falls, starts a fresh run in place of the ended one. A run is
 * never reset in place; a whole new one is prepared, the ended run's unfinished save is removed
 * (a defeated run is never eligible for Continue), and only then does the new run replace the
 * ended one. Any failure leaves the ended run showing and nothing half-done.
 */
public final class RetryRunInteractor implements RetryRunInputBoundary {
    /** Reason given when Retry is asked for while no ended run is active. */
    public static final String NOT_ENDED_MESSAGE = "Only a finished run can be retried.";

    private final RetryRunSessionInterface session;
    private final SavedRunRemovalInterface storage;
    private final RetryRunOutputBoundary presenter;

    /**
     * Connects retrying to the active run, unfinished-save removal and presentation.
     *
     * @param session   non-null access to the active run
     * @param storage   non-null removal of the unfinished save
     * @param presenter non-null outcome recipient
     * @throws NullPointerException if a dependency is null
     */
    public RetryRunInteractor(RetryRunSessionInterface session, SavedRunRemovalInterface storage,
                              RetryRunOutputBoundary presenter) {
        this.session = Objects.requireNonNull(session);
        this.storage = Objects.requireNonNull(storage);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute() {
        presenter.prepareWorkingView();
        try {
            // A living run must never be thrown away unsaved.
            if (!session.hasEndedRun()) {
                presenter.prepareFailView(NOT_ENDED_MESSAGE);
                return;
            }
            session.prepareFreshRun();
            storage.clear();
            session.replaceEndedRun();
            presenter.prepareSuccessView();
        } catch (RunSessionException | RunStorageException error) {
            presenter.prepareFailView(error.getMessage());
        }
    }
}
