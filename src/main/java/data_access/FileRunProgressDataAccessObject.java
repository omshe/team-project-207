package data_access;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.google.gson.stream.MalformedJsonException;
import entity.RunProgress;
import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import use_case.load_run.LoadRunDataAccessInterface;
import use_case.load_run.LoadRunException;
import use_case.save_run.SaveRunDataAccessInterface;
import use_case.save_run.SaveRunException;
import use_case.shared.RunStorageException;
import use_case.start_run.NewRunDataAccessInterface;

/**
 * Reads and atomically replaces the project's single unfinished-run JSON file. Saves are
 * written in format version 2, which adds the enemies defeated so far; version 1 saves, made
 * before that count was kept, still load, with no enemies defeated.
 */
public final class FileRunProgressDataAccessObject
        implements SaveRunDataAccessInterface, LoadRunDataAccessInterface,
        NewRunDataAccessInterface {
    private static final int FIRST_VERSION = 1;
    private static final int FORMAT_VERSION = 2;
    private static final String SAVE_DIRECTORY = "saves";
    private static final String SAVE_FILE = "progress.json";
    private static final String TEMP_PREFIX = "progress-";
    private static final String TEMP_SUFFIX = ".tmp";
    private static final String ENEMIES_DEFEATED = "enemiesDefeated";
    private static final Set<String> FIRST_FIELD_NAMES =
            Set.of("version", "runId", "waveNumber", "health", "elapsedMillis");
    private static final Set<String> FIELD_NAMES = Set.of("version", "runId", "waveNumber",
            "health", "elapsedMillis", ENEMIES_DEFEATED);

    private final Path savePath;

    /**
     * Selects saves/progress.json beneath the supplied project directory without creating it.
     * Relative directories are resolved against the working directory at construction time.
     *
     * @param projectDirectory non-null directory containing the project's saves directory
     * @throws NullPointerException if projectDirectory is null
     */
    public FileRunProgressDataAccessObject(Path projectDirectory) {
        savePath = Objects.requireNonNull(projectDirectory).toAbsolutePath().normalize()
                .resolve(SAVE_DIRECTORY).resolve(SAVE_FILE);
    }

    @Override
    public boolean hasSavedProgress() throws RunStorageException {
        try {
            BasicFileAttributes directory = Files.readAttributes(
                    savePath.getParent(), BasicFileAttributes.class);
            if (!directory.isDirectory()) {
                throw new RunStorageException("The save location is not a directory.", null);
            }
            Files.readAttributes(savePath, BasicFileAttributes.class);
            return true;
        } catch (NoSuchFileException missing) {
            return false;
        } catch (IOException | SecurityException error) {
            throw new RunStorageException("Existing progress could not be checked.", error);
        }
    }

    @Override
    public void clear() throws RunStorageException {
        try {
            Files.deleteIfExists(savePath);
        } catch (IOException | SecurityException error) {
            throw new RunStorageException("The unfinished save could not be removed.", error);
        }
    }

    /**
     * Stores complete UTF-8 JSON in a temporary sibling, flushes it, and atomically replaces
     * the unfinished save. An unsupported atomic move is a failure; no partial-write fallback
     * is attempted. Calls must be serialized by the caller.
     *
     * @param progress non-null validated progress of a living run
     * @throws SaveRunException if writing or replacing the save fails
     * @throws NullPointerException if progress is null
     */
    @Override
    public void save(RunProgress progress) throws SaveRunException {
        Objects.requireNonNull(progress);
        Path temporary = null;
        try {
            Files.createDirectories(savePath.getParent());
            temporary = Files.createTempFile(savePath.getParent(), TEMP_PREFIX, TEMP_SUFFIX);
            writeProgress(temporary, progress);
            Files.move(temporary, savePath,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException error) {
            throw saveFailure(temporary,
                    "The save location does not support safe replacement.", error);
        } catch (IOException | SecurityException error) {
            throw saveFailure(temporary, "Progress could not be stored.", error);
        }
    }

    /**
     * Reads a complete versioned snapshot without changing it or creating directories.
     * Missing files are normal; malformed, incomplete, or unsupported saves are failures.
     *
     * @return validated progress, including zero health, or empty if no save exists
     * @throws LoadRunException if the save cannot be read or its format or values are invalid
     */
    @Override
    public Optional<RunProgress> load() throws LoadRunException {
        try (JsonReader reader = new JsonReader(
                Files.newBufferedReader(savePath, StandardCharsets.UTF_8))) {
            reader.setLenient(false);
            return Optional.of(readProgress(reader));
        } catch (NoSuchFileException error) {
            return Optional.empty();
        } catch (EOFException | MalformedJsonException error) {
            throw new LoadRunException("Saved progress contains invalid JSON.", error);
        } catch (IOException | SecurityException error) {
            throw new LoadRunException("Saved progress could not be read.", error);
        } catch (IllegalArgumentException | IllegalStateException error) {
            throw new LoadRunException("Saved progress contains invalid values.", error);
        }
    }

    private void writeProgress(Path temporary, RunProgress progress) throws IOException {
        try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE);
                JsonWriter writer = new JsonWriter(
                        Channels.newWriter(channel, StandardCharsets.UTF_8.name()))) {
            writer.setIndent("  ");
            writer.beginObject();
            writer.name("version").value(FORMAT_VERSION);
            writer.name("runId").value(progress.getRunId());
            writer.name("waveNumber").value(progress.getWaveNumber());
            writer.name("health").value(progress.getHealth());
            writer.name("elapsedMillis").value(progress.getElapsedMillis());
            writer.name(ENEMIES_DEFEATED).value(progress.getEnemiesDefeated());
            writer.endObject();
            writer.flush();
            channel.force(true);
        }
    }

    private RunProgress readProgress(JsonReader reader) throws IOException, LoadRunException {
        Map<String, String> fields = new HashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (!FIELD_NAMES.contains(name)) {
                throw new LoadRunException(
                        "Saved progress contains an unknown field: " + name + ".");
            }
            if (fields.containsKey(name)) {
                throw new LoadRunException("Saved progress repeats field: " + name + ".");
            }
            JsonToken expected = JsonToken.NUMBER;
            if ("runId".equals(name)) {
                expected = JsonToken.STRING;
            }
            if (reader.peek() != expected) {
                throw new LoadRunException("Saved progress has the wrong type for: " + name + ".");
            }
            fields.put(name, reader.nextString());
        }
        reader.endObject();
        if (reader.peek() != JsonToken.END_DOCUMENT) {
            throw new LoadRunException("Saved progress contains extra content.");
        }
        if (!fields.containsKey("version")) {
            throw new LoadRunException("Saved progress is missing required fields.");
        }
        int version = Integer.parseInt(fields.get("version"));
        Set<String> expected = FIELD_NAMES;
        if (version == FIRST_VERSION) {
            expected = FIRST_FIELD_NAMES;
        } else if (version != FORMAT_VERSION) {
            throw new LoadRunException(
                    "Saved progress uses an unsupported version: " + version + ".");
        }
        for (String name : fields.keySet()) {
            if (!expected.contains(name)) {
                throw new LoadRunException(
                        "Saved progress contains an unknown field: " + name + ".");
            }
        }
        if (!fields.keySet().equals(expected)) {
            throw new LoadRunException("Saved progress is missing required fields.");
        }
        int enemiesDefeated = 0;
        if (version == FORMAT_VERSION) {
            enemiesDefeated = Integer.parseInt(fields.get(ENEMIES_DEFEATED));
        }
        return new RunProgress(fields.get("runId"),
                Integer.parseInt(fields.get("waveNumber")), Integer.parseInt(fields.get("health")),
                Long.parseLong(fields.get("elapsedMillis")), enemiesDefeated);
    }

    private SaveRunException saveFailure(Path temporary, String message, Exception cause) {
        SaveRunException failure = new SaveRunException(message, cause);
        if (temporary != null) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException | SecurityException cleanupError) {
                failure.addSuppressed(cleanupError);
            }
        }
        return failure;
    }
}
