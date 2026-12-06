package data_access;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import use_case.save_run_card.RunCardException;
import use_case.save_run_card.RunCardWriter;

/**
 * Saves run cards to the local disk. The card is first written to a temporary file next to the
 * destination and then moved into place, so a failed save never leaves a half-written card or
 * damages a file that was already there.
 */
public class LocalRunCardFileWriter implements RunCardWriter {
    private static final String TEMP_PREFIX = ".run-card-";
    private static final String TEMP_SUFFIX = ".tmp";

    @Override
    public void write(byte[] png, String destination) throws RunCardException {
        Path target = toPath(destination);
        Path folder = target.toAbsolutePath().getParent();
        if (folder == null || !Files.isDirectory(folder)) {
            throw new RunCardException("The folder " + folder + " does not exist.");
        }
        Path temp = null;
        try {
            temp = Files.createTempFile(folder, TEMP_PREFIX, TEMP_SUFFIX);
            Files.write(temp, png);
            moveIntoPlace(temp, target);
        } catch (IOException | SecurityException error) {
            throw new RunCardException("The game could not write to " + target + ".", error);
        } finally {
            deleteQuietly(temp);
        }
    }

    private static Path toPath(String destination) throws RunCardException {
        try {
            return Paths.get(destination);
        } catch (InvalidPathException error) {
            throw new RunCardException("\"" + destination + "\" is not a valid file name.",
                    error);
        }
    }

    private static void moveIntoPlace(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException error) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteQuietly(Path temp) {
        if (temp == null) {
            return;
        }
        try {
            Files.deleteIfExists(temp);
        } catch (IOException error) {
            // Leaving a stray temporary file is harmless; the save's outcome is already known.
        }
    }
}
