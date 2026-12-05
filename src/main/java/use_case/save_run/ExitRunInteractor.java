package use_case.save_run;

import entity.RunProgress;
import java.util.Objects;
import java.util.Optional;
import use_case.shared.RunFreezeInterface;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;
import use_case.shared.SavedRunRemovalInterface;

/** Freezes a run once and persists the same snapshot on every exit retry. */
public final class ExitRunInteractor implements ExitRunInputBoundary {
    private final RunFreezeInterface session;
    private final SavedRunRemovalInterface removal;
    private final ExitRunOutputBoundary presenter;
    private final SaveRunInputBoundary saver;
    private Optional<RunProgress> frozen;
    private boolean closed;

    /**
     * Connects safe snapshot capture and unfinished-save storage to exit presentation.
     *
     * @param session non-null session freeze boundary
     * @param storage non-null atomic save destination
     * @param removal non-null defeated-save removal boundary
     * @param presenter non-null outcome recipient
     * @param maximumHealth positive health limit
     * @throws NullPointerException if a dependency is null
     * @throws IllegalArgumentException if maximumHealth is not positive
     */
    public ExitRunInteractor(RunFreezeInterface session, SaveRunDataAccessInterface storage,
                            SavedRunRemovalInterface removal, ExitRunOutputBoundary presenter,
                            int maximumHealth) {
        this.session = Objects.requireNonNull(session);
        this.removal = Objects.requireNonNull(removal);
        this.presenter = Objects.requireNonNull(presenter);
        saver = new SaveRunInteractor(() -> frozen, storage, new SaveRunOutputBoundary() {
            @Override
            public void prepareSuccessView(SaveRunOutputData outputData) {
                close();
            }

            @Override
            public void prepareFailView(String message) {
                presenter.prepareFailView(message);
            }
        }, maximumHealth);
    }

    @Override
    public void execute() {
        if (closed) {
            return;
        }
        presenter.prepareWorkingView();
        try {
            if (frozen == null) {
                frozen = session.freeze();
            }
            if (frozen.isEmpty()) {
                close();
            } else if (frozen.get().getHealth() == 0) {
                removal.clear();
                close();
            } else {
                saver.execute(new SaveRunInputData());
            }
        } catch (RunSessionException | RunStorageException error) {
            presenter.prepareFailView(error.getMessage());
        }
    }

    private void close() {
        closed = true;
        presenter.prepareSuccessView();
    }
}
