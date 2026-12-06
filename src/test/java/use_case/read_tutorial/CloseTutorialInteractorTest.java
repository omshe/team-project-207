package use_case.read_tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that leaving the tutorial shows the main menu again exactly once. */
class CloseTutorialInteractorTest {
    @Test
    void closingPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        CloseTutorialInteractor interactor = new CloseTutorialInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements CloseTutorialOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
