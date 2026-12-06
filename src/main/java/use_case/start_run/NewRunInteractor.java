package use_case.start_run;

import java.util.Objects;
import use_case.shared.RunActivationInterface;
import use_case.shared.RunSessionException;
import use_case.shared.RunStorageException;

/** Protects existing progress before preparing and activating a fresh run. */
public final class NewRunInteractor implements NewRunInputBoundary {
    private final NewRunDataAccessInterface storage;
    private final NewRunPreparationInterface preparation;
    private final RunActivationInterface activation;
    private final NewRunOutputBoundary presenter;
    private boolean awaitingConfirmation;

    /**
     * Connects new-run preparation to storage and presentation.
     *
     * @param storage non-null unfinished-save access
     * @param preparation non-null fresh-session factory
     * @param activation non-null session activation boundary
     * @param presenter non-null outcome recipient
     * @throws NullPointerException if a dependency is null
     */
    public NewRunInteractor(NewRunDataAccessInterface storage,
                            NewRunPreparationInterface preparation,
                            RunActivationInterface activation, NewRunOutputBoundary presenter) {
        this.storage = Objects.requireNonNull(storage);
        this.preparation = Objects.requireNonNull(preparation);
        this.activation = Objects.requireNonNull(activation);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(NewRunInputData inputData) {
        if (inputData == null || activation.hasActiveRun()) {
            presenter.prepareFailView("A new run cannot be started now.");
            return;
        }
        presenter.prepareWorkingView();
        try {
            boolean saved = storage.hasSavedProgress();
            if (saved && !(awaitingConfirmation && inputData.isReplacementConfirmed())) {
                awaitingConfirmation = true;
                presenter.prepareConfirmationView();
                return;
            }
            preparation.prepareNewRun();
            if (saved) {
                storage.clear();
            }
            activation.activate();
            awaitingConfirmation = false;
            presenter.prepareSuccessView();
        } catch (RunStorageException | RunSessionException error) {
            presenter.prepareFailView(error.getMessage());
        }
    }
}
