package view;

/** Supplies the dungeon picture used as the run card's background. */
public interface RunCardBackground {
    /**
     * Returns the background picture. Call it on Swing's thread. It always returns a usable
     * picture, falling back to a bundled one if the dungeon cannot be captured.
     *
     * @return the picture, JPEG-encoded; never null or empty
     */
    byte[] captureJpeg();
}
