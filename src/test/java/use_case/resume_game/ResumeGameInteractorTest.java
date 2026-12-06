package use_case.resume_game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that resuming shows the resumed run exactly once. */
class ResumeGameInteractorTest {
    @Test
    void resumingPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        ResumeGameInteractor interactor = new ResumeGameInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements ResumeGameOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
