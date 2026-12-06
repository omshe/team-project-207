package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.RunProgress;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.load_run.LoadRunDataAccessInterface;
import use_case.load_run.LoadRunException;
import use_case.save_run.SaveRunDataAccessInterface;
import use_case.save_run.SaveRunException;
import use_case.shared.RunStorageException;

/** Checks JSON files, exact numeric values, and safe replacement in temporary directories. */
class FileRunProgressDataAccessObjectTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 9007199254740993L;
    private static final int SAVED_ENEMIES = 31;
    private static final String VALID_JSON = "{\"version\":1,\"runId\":\"run-1\","
            + "\"waveNumber\":7,\"health\":42,\"elapsedMillis\":9007199254740993}";
    private static final String VALID_V2_JSON = "{\"version\":2,\"runId\":\"run-1\","
            + "\"waveNumber\":7,\"health\":42,\"elapsedMillis\":9007199254740993,"
            + "\"enemiesDefeated\":31}";
    private static final Set<String> FIELD_NAMES = Set.of("version", "runId", "waveNumber",
            "health", "elapsedMillis", "enemiesDefeated");

    @TempDir
    private Path projectDirectory;

    private Path savePath;
    private FileRunProgressDataAccessObject storage;

    @BeforeEach
    void setUp() {
        savePath = projectDirectory.resolve("saves/progress.json");
        storage = new FileRunProgressDataAccessObject(projectDirectory);
    }

    @Test
    void treatsMissingSaveAsNormalWithoutCreatingFiles() throws LoadRunException {
        assertTrue(storage.load().isEmpty());
        assertFalse(Files.exists(savePath.getParent()));
    }

    @Test
    void presenceAndRemovalDoNotCreateAnAbsentSaveDirectory() throws RunStorageException {
        assertFalse(storage.hasSavedProgress());
        storage.clear();

        assertFalse(Files.exists(savePath.getParent()));
    }

    @Test
    void corruptDataStillRequiresReplacementConsent() throws IOException, RunStorageException {
        writeJson("broken");

        assertTrue(storage.hasSavedProgress());
        assertEquals("broken", Files.readString(savePath));
    }

    @Test
    void removesOnlyUnfinishedProgressAndAllowsRepeatedCleanup()
            throws IOException, RunStorageException {
        writeJson(VALID_JSON);
        Path history = savePath.resolveSibling("history.json");
        Files.writeString(history, "keep completed runs");

        storage.clear();
        storage.clear();

        assertFalse(storage.hasSavedProgress());
        assertEquals("keep completed runs", Files.readString(history));
    }

    @Test
    void failedRemovalPreservesObstructingData() throws IOException, RunStorageException {
        Files.createDirectories(savePath);
        Path child = savePath.resolve("keep.txt");
        Files.writeString(child, "keep");
        assertTrue(storage.hasSavedProgress());

        assertThrows(RunStorageException.class, () -> storage.clear());

        assertEquals("keep", Files.readString(child));
    }

    @Test
    void savesVersionedJsonAndLoadsExactValuesThroughFreshStorage()
            throws SaveRunException, LoadRunException, IOException {
        RunProgress progress = new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS,
                SAVED_ENEMIES);
        SaveRunDataAccessInterface writer = storage;

        writer.save(progress);

        JsonObject json = JsonParser.parseString(Files.readString(savePath)).getAsJsonObject();
        assertEquals(FIELD_NAMES, json.keySet());
        assertEquals(2, json.get("version").getAsInt());
        assertEquals(SAVED_ENEMIES, json.get("enemiesDefeated").getAsInt());
        assertTrue(json.getAsJsonPrimitive("runId").isString());
        assertTrue(json.getAsJsonPrimitive("elapsedMillis").isNumber());
        LoadRunDataAccessInterface reader = new FileRunProgressDataAccessObject(projectDirectory);
        RunProgress loaded = reader.load().orElseThrow();
        assertProgress(progress, loaded);
        assertOnlySaveRemains();
    }

    @Test
    void replacesTheSingleSlotWithoutLeavingOldContentOrTemporaryFiles()
            throws SaveRunException, LoadRunException, IOException {
        storage.save(new RunProgress("a-longer-previous-run-identity", SAVED_WAVE,
                SAVED_HEALTH, SAVED_MILLIS));
        RunProgress replacement = new RunProgress("new-run", 1, 1, 0);

        storage.save(replacement);

        assertProgress(replacement, new FileRunProgressDataAccessObject(projectDirectory)
                .load().orElseThrow());
        assertOnlySaveRemains();
    }

    @Test
    void preservesUnicodeAndEscapedCharactersInRunIdentity()
            throws SaveRunException, LoadRunException {
        RunProgress progress = new RunProgress("run-é-雪-\"quoted\"-\\-\n", SAVED_WAVE,
                SAVED_HEALTH, SAVED_MILLIS);

        storage.save(progress);

        assertProgress(progress, storage.load().orElseThrow());
    }

    @Test
    void loadsSupportedIntegerLimitsWithoutOverflowOrRounding()
            throws IOException, LoadRunException {
        writeJson("{\"version\":1,\"runId\":\"run-1\",\"waveNumber\":2147483647,"
                + "\"health\":2147483647,\"elapsedMillis\":9223372036854775807}");

        RunProgress loaded = storage.load().orElseThrow();

        assertEquals(Integer.MAX_VALUE, loaded.getWaveNumber());
        assertEquals(Integer.MAX_VALUE, loaded.getHealth());
        assertEquals(Long.MAX_VALUE, loaded.getElapsedMillis());
    }

    @Test
    void leavesDefeatEligibilityToTheUseCase() throws IOException, LoadRunException {
        writeJson(VALID_JSON.replace("\"health\":42", "\"health\":0"));

        assertEquals(0, storage.load().orElseThrow().getHealth());
    }

    @Test
    void acceptsFieldReorderingAndWhitespaceWithoutChangingTheFile()
            throws IOException, LoadRunException {
        String json = " {\r\n \"health\":42,\"elapsedMillis\":9007199254740993,"
                + "\"waveNumber\":7,\"runId\":\"run-1\",\"version\":1\r\n} \n";
        writeJson(json);

        assertEquals(SAVED_MILLIS, storage.load().orElseThrow().getElapsedMillis());
        assertEquals(json, Files.readString(savePath));
    }

    @Test
    void ignoresAbandonedTemporaryFilesWhenTheSaveIsMissing()
            throws IOException, LoadRunException {
        Files.createDirectories(savePath.getParent());
        Path abandoned = savePath.resolveSibling("progress-abandoned.tmp");
        Files.writeString(abandoned, VALID_JSON);

        assertTrue(storage.load().isEmpty());
        assertEquals(VALID_JSON, Files.readString(abandoned));
        assertFalse(Files.exists(savePath));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " \r\n\t", "null", "[]", "true", "\"run\"", "{", "{}"})
    void rejectsMissingOrInvalidRootObjectsWithoutChangingTheFile(String json) throws IOException {
        assertRejectedUnchanged(json);
    }

    @ParameterizedTest
    @ValueSource(strings = {"version", "runId", "waveNumber", "health", "elapsedMillis"})
    void rejectsEveryMissingRequiredField(String field) throws IOException {
        JsonObject json = JsonParser.parseString(VALID_JSON).getAsJsonObject();
        json.remove(field);

        assertRejectedUnchanged(json.toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "version|0", "version|2", "version|3", "version|-1", "version|1.0", "version|1e0",
            "version|2147483648", "version|\"1\"", "version|null",
            "runId|null", "runId|42", "runId|false", "runId|\"\"", "runId|\"   \"",
            "waveNumber|0", "waveNumber|-1", "waveNumber|7.5", "waveNumber|7e0",
            "waveNumber|2147483648", "waveNumber|\"7\"", "waveNumber|true", "waveNumber|null",
            "health|-1", "health|2147483648", "health|42.5", "health|\"42\"", "health|null",
            "elapsedMillis|-1", "elapsedMillis|9223372036854775808", "elapsedMillis|1.5",
            "elapsedMillis|\"100\"", "elapsedMillis|null", "elapsedMillis|[]", "elapsedMillis|{}"
    })
    void rejectsWrongTypesInvalidValuesAndUnsupportedVersions(String field, String value)
            throws IOException {
        JsonObject json = JsonParser.parseString(VALID_JSON).getAsJsonObject();
        json.add(field, JsonParser.parseString(value));

        assertRejectedUnchanged(json.toString());
    }

    @Test
    void loadsFirstVersionSavesWithNoEnemiesDefeated() throws IOException, LoadRunException {
        writeJson(VALID_JSON);

        RunProgress loaded = storage.load().orElseThrow();

        assertProgress(new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS), loaded);
        assertEquals(0, loaded.getEnemiesDefeated());
    }

    @Test
    void loadsSecondVersionSavesWithTheirEnemiesDefeated() throws IOException, LoadRunException {
        writeJson(VALID_V2_JSON);

        assertEquals(SAVED_ENEMIES, storage.load().orElseThrow().getEnemiesDefeated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "2147483648", "3.5", "\"3\"", "null"})
    void rejectsInvalidEnemiesDefeated(String value) throws IOException {
        JsonObject json = JsonParser.parseString(VALID_V2_JSON).getAsJsonObject();
        json.add("enemiesDefeated", JsonParser.parseString(value));

        assertRejectedUnchanged(json.toString());
    }

    @Test
    void enemiesDefeatedBelongOnlyToSecondVersionSaves() throws IOException {
        JsonObject missing = JsonParser.parseString(VALID_V2_JSON).getAsJsonObject();
        missing.remove("enemiesDefeated");
        assertRejectedUnchanged(missing.toString());
        JsonObject early = JsonParser.parseString(VALID_JSON).getAsJsonObject();
        early.addProperty("enemiesDefeated", SAVED_ENEMIES);
        assertRejectedUnchanged(early.toString());
    }

    @Test
    void rejectsUnknownAndRepeatedFields() throws IOException {
        assertRejectedUnchanged(VALID_JSON.replace("{", "{\"extra\":1,"));
        assertRejectedUnchanged(VALID_JSON.replace("{", "{\"version\":1,"));
        assertRejectedUnchanged(VALID_JSON.replace("{", "{\"runId\":\"different-run\","));
    }

    @Test
    void rejectsMalformedAndLenientJsonSyntax() throws IOException {
        assertRejectedUnchanged("// save\n" + VALID_JSON);
        assertRejectedUnchanged("/* save */" + VALID_JSON);
        assertRejectedUnchanged(VALID_JSON.replace('"', '\''));
        assertRejectedUnchanged(VALID_JSON.replace("\"version\"", "version"));
        assertRejectedUnchanged(VALID_JSON.replace("}", ",}"));
        assertRejectedUnchanged(VALID_JSON.substring(0, VALID_JSON.length() - 1));
        assertRejectedUnchanged(VALID_JSON + VALID_JSON);
        assertRejectedUnchanged(VALID_JSON + " trailing content");
    }

    @Test
    void reportsMalformedUtf8AsLoadingFailure() throws IOException {
        Files.createDirectories(savePath.getParent());
        byte[] invalid = {(byte) 0xc3, (byte) 0x28};
        Files.write(savePath, invalid);

        LoadRunException error = assertThrows(LoadRunException.class, () -> storage.load());

        assertNotNull(error.getCause());
        assertEquals(invalid.length, Files.size(savePath));
    }

    @Test
    void rereadsChangedFilesInsteadOfCachingEarlierProgress() throws IOException, LoadRunException {
        writeJson(VALID_JSON);
        assertTrue(storage.load().isPresent());
        writeJson("broken");
        assertThrows(LoadRunException.class, () -> storage.load());
        Files.delete(savePath);
        assertTrue(storage.load().isEmpty());
        writeJson(VALID_JSON);
        assertEquals(SAVED_WAVE, storage.load().orElseThrow().getWaveNumber());
    }

    @Test
    void reportsBlockedSaveDirectoryWithoutChangingTheObstruction() throws IOException {
        Files.writeString(savePath.getParent(), "existing file");

        SaveRunException error = assertThrows(SaveRunException.class,
                () -> storage.save(new RunProgress("run-1", SAVED_WAVE,
                        SAVED_HEALTH, SAVED_MILLIS)));

        assertNotNull(error.getCause());
        assertEquals("existing file", Files.readString(savePath.getParent()));
        assertThrows(LoadRunException.class, () -> storage.load());
        assertThrows(RunStorageException.class, () -> storage.hasSavedProgress());
    }

    @Test
    void cleansTemporaryFilesWhenReplacementFails() throws IOException {
        Files.createDirectories(savePath);
        Path obstruction = savePath.resolve("keep.txt");
        Files.writeString(obstruction, "keep");

        SaveRunException error = assertThrows(SaveRunException.class,
                () -> storage.save(new RunProgress("run-1", SAVED_WAVE,
                        SAVED_HEALTH, SAVED_MILLIS)));

        assertNotNull(error.getCause());
        assertEquals("keep", Files.readString(obstruction));
        assertOnlySaveRemains();
        assertThrows(LoadRunException.class, () -> storage.load());
    }

    @Test
    void preservesValidSaveWhenTheDirectoryIsNotWritable() throws IOException, LoadRunException {
        writeJson(VALID_JSON);
        Path directory = savePath.getParent();
        assumeTrue(Files.getFileAttributeView(directory, PosixFileAttributeView.class) != null);
        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(directory);
        try {
            Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("r-x------"));
            assumeFalse(Files.isWritable(directory), "The current user bypasses permissions.");

            assertThrows(SaveRunException.class,
                    () -> storage.save(new RunProgress("replacement", 1, 1, 0)));

            assertEquals(VALID_JSON, Files.readString(savePath));
            assertEquals("run-1", storage.load().orElseThrow().getRunId());
            assertOnlySaveRemains();
        } finally {
            Files.setPosixFilePermissions(directory, originalPermissions);
        }
    }

    @Test
    void reportsUnreadableSaveAsFailureInsteadOfMissingProgress() throws IOException {
        writeJson(VALID_JSON);
        assumeTrue(Files.getFileAttributeView(savePath, PosixFileAttributeView.class) != null);
        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(savePath);
        try {
            Files.setPosixFilePermissions(savePath, Set.of());
            assumeFalse(Files.isReadable(savePath), "The current user bypasses permissions.");

            LoadRunException error = assertThrows(LoadRunException.class, () -> storage.load());

            assertNotNull(error.getCause());
        } finally {
            Files.setPosixFilePermissions(savePath, originalPermissions);
        }
        assertEquals(VALID_JSON, Files.readString(savePath));
    }

    private void writeJson(String json) throws IOException {
        Files.createDirectories(savePath.getParent());
        Files.writeString(savePath, json, StandardCharsets.UTF_8);
    }

    private void assertRejectedUnchanged(String json) throws IOException {
        writeJson(json);

        LoadRunException error = assertThrows(LoadRunException.class, () -> storage.load());

        assertFalse(error.getMessage().isBlank());
        assertEquals(json, Files.readString(savePath));
        assertOnlySaveRemains();
    }

    private void assertOnlySaveRemains() throws IOException {
        try (Stream<Path> files = Files.list(savePath.getParent())) {
            assertEquals(Set.of(savePath), files.collect(Collectors.toSet()));
        }
    }

    private void assertProgress(RunProgress expected, RunProgress actual) {
        assertEquals(expected.getRunId(), actual.getRunId());
        assertEquals(expected.getWaveNumber(), actual.getWaveNumber());
        assertEquals(expected.getHealth(), actual.getHealth());
        assertEquals(expected.getElapsedMillis(), actual.getElapsedMillis());
        assertEquals(expected.getEnemiesDefeated(), actual.getEnemiesDefeated());
    }
}
