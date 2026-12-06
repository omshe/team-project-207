package use_case.pause_game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that pausing shows the paused run exactly once. */
class PauseGameInteractorTest {
    @Test
    void pausingPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        PauseGameInteractor interactor = new PauseGameInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements PauseGameOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
