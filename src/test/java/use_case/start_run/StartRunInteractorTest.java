package use_case.start_run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that starting a run shows the started run exactly once. */
class StartRunInteractorTest {
    @Test
    void startingRunPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        StartRunInteractor interactor = new StartRunInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements StartRunOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
