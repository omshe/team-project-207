package use_case.save_run_card;

import java.util.Arrays;

/** Where to save the run card, and the dungeon picture to use as its background. */
public final class SaveRunCardInputData {
    private final String destination;
    private final byte[] backgroundJpeg;

    /**
     * Creates the input data. The background is copied, so later changes to the array do not
     * affect it.
     *
     * @param destination    path of the PNG file to write, as the player chose it; must not be
     *                       null or blank
     * @param backgroundJpeg the background picture, JPEG-encoded; must not be null or empty
     * @throws IllegalArgumentException if the destination is blank or the background is empty
     */
    public SaveRunCardInputData(String destination, byte[] backgroundJpeg) {
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("A run card needs a destination");
        }
        if (backgroundJpeg == null || backgroundJpeg.length == 0) {
            throw new IllegalArgumentException("A run card needs a background picture");
        }
        this.destination = destination;
        this.backgroundJpeg = Arrays.copyOf(backgroundJpeg, backgroundJpeg.length);
    }

    /**
     * Returns the path of the PNG file to write.
     *
     * @return the destination; never blank
     */
    public String getDestination() {
        return destination;
    }

    /**
     * Returns the background picture.
     *
     * @return a copy of the JPEG bytes; never empty
     */
    public byte[] getBackgroundJpeg() {
        return Arrays.copyOf(backgroundJpeg, backgroundJpeg.length);
    }
}
