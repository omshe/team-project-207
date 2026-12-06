package use_case.save_run_card;

/** Saves a finished run card image. */
public interface RunCardWriter {
    /**
     * Writes the card to a destination, replacing any file already there. Either the whole
     * card is written or, on failure, any file that was already at the destination is left as
     * it was.
     *
     * @param png         the PNG-encoded card; never null or empty
     * @param destination path of the file to write; never blank
     * @throws RunCardException if the card could not be written, with a message saying why
     *                          that a player can read
     */
    void write(byte[] png, String destination) throws RunCardException;
}
