package data_access;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.save_run_card.RunCardException;

/** Checks that cards are written whole, replace old files, and fail without leaving debris. */
class LocalRunCardFileWriterTest {
    private final LocalRunCardFileWriter writer = new LocalRunCardFileWriter();

    @TempDir
    Path folder;

    @Test
    void writesTheCardAndLeavesNoTemporaryFile() throws Exception {
        Path target = folder.resolve("dungeon-run.png");

        writer.write(new byte[] {1, 2, 3}, target.toString());

        assertArrayEquals(new byte[] {1, 2, 3}, Files.readAllBytes(target));
        assertEquals(List.of("dungeon-run.png"), fileNames());
    }

    @Test
    void replacesAnExistingFile() throws Exception {
        Path target = folder.resolve("dungeon-run.png");
        Files.write(target, new byte[] {9, 9, 9, 9});

        writer.write(new byte[] {4}, target.toString());

        assertArrayEquals(new byte[] {4}, Files.readAllBytes(target));
    }

    @Test
    void missingFolderFailsWithoutCreatingAnything() {
        Path target = folder.resolve("missing").resolve("dungeon-run.png");

        RunCardException error = assertThrows(RunCardException.class,
                () -> writer.write(new byte[] {1}, target.toString()));

        assertEquals("The folder " + target.getParent() + " does not exist.",
                error.getMessage());
    }

    @Test
    void failedMoveKeepsTheOldFileAndCleansUp() throws Exception {
        // A folder sits where the card should go, so the final move cannot replace it.
        Path target = folder.resolve("dungeon-run.png");
        Files.createDirectory(target);
        Files.write(target.resolve("keep.txt"), new byte[] {7});

        assertThrows(RunCardException.class,
                () -> writer.write(new byte[] {1}, target.toString()));

        assertArrayEquals(new byte[] {7}, Files.readAllBytes(target.resolve("keep.txt")));
        assertEquals(List.of("dungeon-run.png"), fileNames());
    }

    private List<String> fileNames() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(path -> path.getFileName().toString()).sorted()
                    .collect(Collectors.toList());
        }
    }
}
