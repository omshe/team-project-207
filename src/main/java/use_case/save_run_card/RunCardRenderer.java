package use_case.save_run_card;

import entity.RunSummary;

/** Turns a run's results and a background picture into a finished run card image. */
public interface RunCardRenderer {
    /**
     * Renders the run card: the background edge to edge, a dark gradient over it, and the
     * results as text. A successful call always returns a complete 1200 x 630 PNG.
     *
     * @param summary        the results to show; never null
     * @param backgroundJpeg the background picture, JPEG-encoded; never null or empty
     * @return the PNG-encoded card; never null or empty
     * @throws RunCardException if no usable card could be made, with a message saying why that
     *                          a player can read
     */
    byte[] render(RunSummary summary, byte[] backgroundJpeg) throws RunCardException;
}
