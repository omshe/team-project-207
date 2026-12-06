package use_case.quit_game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that quitting shows the quit exactly once. */
class QuitGameInteractorTest {
    @Test
    void quittingPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        QuitGameInteractor interactor = new QuitGameInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements QuitGameOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
