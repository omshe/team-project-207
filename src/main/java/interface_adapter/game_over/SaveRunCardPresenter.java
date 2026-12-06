package interface_adapter.game_over;

import use_case.save_run_card.SaveRunCardOutputBoundary;
import use_case.save_run_card.SaveRunCardOutputData;

/**
 * Turns the progress and outcome of saving a run card into status lines for the death screen.
 * A preview from an earlier successful save stays until a newer card is saved.
 */
public class SaveRunCardPresenter implements SaveRunCardOutputBoundary {
    /** Status line while the card is being generated. */
    public static final String GENERATING_MESSAGE = "Generating your run card...";
    /** Status line while the card is being written. */
    public static final String SAVING_MESSAGE = "Saving your run card...";
    /** Start of the status line after a successful save; the destination follows. */
    public static final String SAVED_PREFIX = "Run card saved to ";

    private final RunCardViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel where the status is stored; must not be null
     */
    public SaveRunCardPresenter(RunCardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareGeneratingView() {
        viewModel.setState(new RunCardState(true, GENERATING_MESSAGE, false, previousPreview()));
    }

    @Override
    public void prepareSavingView() {
        viewModel.setState(new RunCardState(true, SAVING_MESSAGE, false, previousPreview()));
    }

    @Override
    public void prepareSuccessView(SaveRunCardOutputData outputData) {
        viewModel.setState(new RunCardState(false, SAVED_PREFIX + outputData.getDestination(),
                false, outputData.getPng()));
    }

    @Override
    public void prepareFailView(String message) {
        viewModel.setState(new RunCardState(false, message, true, previousPreview()));
    }

    private byte[] previousPreview() {
        return viewModel.getState().getPreviewPng();
    }
}
