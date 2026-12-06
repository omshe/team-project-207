package use_case.save_run_card;

import entity.RunSummary;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Application rules for saving a run card: generate the card for the finished run once, then
 * write it to the chosen destination.
 *
 * <ul>
 *   <li>Only one save runs at a time; a request made during another is ignored.</li>
 *   <li>A card that was generated for this run is reused, so saving again (for example after
 *       the disk refused the first destination) never asks the renderer twice.</li>
 *   <li>If rendering fails, nothing is written and the run's results stay as they were, so
 *       the player can retry.</li>
 * </ul>
 */
public class SaveRunCardInteractor implements SaveRunCardInputBoundary {
    private final SaveRunCardDataAccessInterface dataAccess;
    private final RunCardRenderer renderer;
    private final RunCardWriter writer;
    private final SaveRunCardOutputBoundary presenter;
    private final AtomicBoolean busy = new AtomicBoolean(false);
    // The last generated card and the run it belongs to. Only touched while busy is held.
    private RunSummary cardOwner;
    private byte[] card;

    /**
     * Creates the interactor.
     *
     * @param dataAccess where the finished run's results come from; must not be null
     * @param renderer   makes the card image; must not be null
     * @param writer     saves the card image; must not be null
     * @param presenter  shows the progress and outcome; must not be null
     */
    public SaveRunCardInteractor(SaveRunCardDataAccessInterface dataAccess,
                                 RunCardRenderer renderer, RunCardWriter writer,
                                 SaveRunCardOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.renderer = renderer;
        this.writer = writer;
        this.presenter = presenter;
    }

    @Override
    public void execute(SaveRunCardInputData inputData) {
        if (!busy.compareAndSet(false, true)) {
            return;
        }
        try {
            save(inputData);
        } finally {
            busy.set(false);
        }
    }

    private void save(SaveRunCardInputData inputData) {
        RunSummary summary = dataAccess.getFinishedRun();
        if (summary == null) {
            presenter.prepareFailView("There is no finished run to save yet.");
            return;
        }

        byte[] png = card;
        if (cardOwner != summary) {
            presenter.prepareGeneratingView();
            try {
                png = renderer.render(summary, inputData.getBackgroundJpeg());
            } catch (RunCardException error) {
                presenter.prepareFailView("The run card could not be generated. "
                        + error.getMessage() + " Try again in a moment.");
                return;
            }
            cardOwner = summary;
            card = png;
        }

        presenter.prepareSavingView();
        try {
            writer.write(png, inputData.getDestination());
        } catch (RunCardException error) {
            presenter.prepareFailView("The run card could not be saved. " + error.getMessage()
                    + " Choose another location to try again.");
            return;
        }
        presenter.prepareSuccessView(new SaveRunCardOutputData(inputData.getDestination(), png));
    }
}
