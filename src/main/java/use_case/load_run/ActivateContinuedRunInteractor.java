package use_case.load_run;

import java.util.Objects;
import use_case.shared.RunActivationInterface;
import use_case.shared.RunSessionException;

/** Activates a freshly restored run only after save validation and preparation succeed. */
public final class ActivateContinuedRunInteractor implements LoadRunInputBoundary {
    private final LoadRunInputBoundary continuation;
    private final RunActivationInterface activation;
    private final LoadRunOutputBoundary presenter;

    /**
     * Connects validated continuation to activation and the final result display.
     *
     * @param storage non-null saved-progress source
     * @param restoration non-null preparation boundary
     * @param activation non-null activation boundary
     * @param presenter non-null final outcome recipient
     * @param maximumHealth positive configured health limit
     * @throws NullPointerException if a dependency is null
     * @throws IllegalArgumentException if maximumHealth is not positive
     */
    public ActivateContinuedRunInteractor(LoadRunDataAccessInterface storage,
            RunRestorationInterface restoration, RunActivationInterface activation,
            LoadRunOutputBoundary presenter, int maximumHealth) {
        this.activation = Objects.requireNonNull(activation);
        this.presenter = Objects.requireNonNull(presenter);
        continuation = new ContinueRunInteractor(storage, restoration,
                new ActivationOutput(), maximumHealth);
    }

    @Override
    public void execute(LoadRunInputData inputData) {
        if (activation.hasActiveRun()) {
            presenter.prepareFailView("A run is already active.");
            return;
        }
        continuation.execute(inputData);
    }

    /** Activates a prepared session before forwarding success to presentation. */
    private final class ActivationOutput implements LoadRunOutputBoundary {
        @Override
        public void prepareSuccessView(LoadRunOutputData outputData) {
            try {
                activation.activate();
                presenter.prepareSuccessView(outputData);
            } catch (RunSessionException error) {
                presenter.prepareFailView(error.getMessage());
            }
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
