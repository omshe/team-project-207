package use_case.read_tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks that opening the tutorial shows it exactly once. */
class OpenTutorialInteractorTest {
    @Test
    void openingPreparesTheSuccessViewOnce() {
        RecordingPresenter presenter = new RecordingPresenter();
        OpenTutorialInteractor interactor = new OpenTutorialInteractor(presenter);

        interactor.execute();

        assertEquals(1, presenter.successViews);
    }

    /** Counts the success views it is asked to prepare. */
    private static final class RecordingPresenter implements OpenTutorialOutputBoundary {
        private int successViews;

        @Override
        public void prepareSuccessView() {
            successViews++;
        }
    }
}
