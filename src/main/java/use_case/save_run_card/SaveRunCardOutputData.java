package use_case.save_run_card;

import java.util.Arrays;

/** A run card that has been saved, and where it was saved. */
public final class SaveRunCardOutputData {
    private final String destination;
    private final byte[] png;

    /**
     * Creates the output data. The image is copied, so later changes to the array do not
     * affect it.
     *
     * @param destination where the card was saved; never blank
     * @param png         the PNG-encoded card that was saved; never null or empty
     */
    public SaveRunCardOutputData(String destination, byte[] png) {
        this.destination = destination;
        this.png = Arrays.copyOf(png, png.length);
    }

    /**
     * Returns where the card was saved.
     *
     * @return the destination path; never blank
     */
    public String getDestination() {
        return destination;
    }

    /**
     * Returns the saved card, for a preview.
     *
     * @return a copy of the PNG bytes; never empty
     */
    public byte[] getPng() {
        return Arrays.copyOf(png, png.length);
    }
}
