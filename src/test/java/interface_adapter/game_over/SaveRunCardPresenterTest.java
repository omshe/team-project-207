package interface_adapter.game_over;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import use_case.save_run_card.SaveRunCardOutputData;

/** Checks the status lines and preview the presenter writes for each step of saving. */
class SaveRunCardPresenterTest {
    private final RunCardViewModel viewModel = new RunCardViewModel();
    private final SaveRunCardPresenter presenter = new SaveRunCardPresenter(viewModel);

    @Test
    void progressViewsAreBusyAndNotErrors() {
        presenter.prepareGeneratingView();
        assertTrue(viewModel.getState().isBusy());
        assertFalse(viewModel.getState().isError());
        assertEquals(SaveRunCardPresenter.GENERATING_MESSAGE, viewModel.getState().getMessage());

        presenter.prepareSavingView();
        assertTrue(viewModel.getState().isBusy());
        assertEquals(SaveRunCardPresenter.SAVING_MESSAGE, viewModel.getState().getMessage());
    }

    @Test
    void successShowsWhereTheCardWentAndItsPreview() {
        presenter.prepareSuccessView(new SaveRunCardOutputData("/cards/run.png",
                new byte[] {1, 2}));

        RunCardState state = viewModel.getState();
        assertFalse(state.isBusy());
        assertFalse(state.isError());
        assertEquals("Run card saved to /cards/run.png", state.getMessage());
        assertArrayEquals(new byte[] {1, 2}, state.getPreviewPng());
    }

    @Test
    void failureIsAnErrorThatKeepsAnEarlierPreview() {
        presenter.prepareSuccessView(new SaveRunCardOutputData("a.png", new byte[] {4}));

        presenter.prepareFailView("The run card could not be saved.");

        RunCardState state = viewModel.getState();
        assertFalse(state.isBusy());
        assertTrue(state.isError());
        assertEquals("The run card could not be saved.", state.getMessage());
        assertArrayEquals(new byte[] {4}, state.getPreviewPng());
    }

    @Test
    void startsIdleWithNoPreview() {
        assertFalse(viewModel.getState().isBusy());
        assertEquals("", viewModel.getState().getMessage());
        assertNull(viewModel.getState().getPreviewPng());
    }
}
