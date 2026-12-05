package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks saved-wave spawning, retry behaviour, and clear rewards through the existing spawner. */
class RestoredWaveTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 4;
    private static final int MAXIMUM_HEALTH = 10;
    private static final int WORLD_SIZE = 1000;
    private static final int PLAYER_POSITION = 500;
    private static final int SIZE = 20;
    private static final int BASE_COUNT = 3;
    private static final int MAX_COUNT = 10;
    private static final double SPEED = 2;
    private static final double SPEED_GAIN = 0.03;
    private static final double MAX_SPEED_GAIN = 0.3;
    private static final double EPSILON = 0.000001;

    private final Player player = new Player(PLAYER_POSITION, PLAYER_POSITION, SIZE, 1,
            MAXIMUM_HEALTH, SAVED_HEALTH);
    private final EnemyWave wave = new EnemyWave(SAVED_WAVE);
    private final RecordingRoster roster = new RecordingRoster();
    private final RecordingOutput output = new RecordingOutput();
    private boolean blocked;
    private final MobWaveSettings settings = new MobWaveSettings(BASE_COUNT, SIZE, SIZE,
            SPEED, 1, 0, 1, MAX_COUNT, 1, SPEED_GAIN, MAX_SPEED_GAIN);
    private final GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(
            new InMemoryEnemyWaveDataAccessObject(player, wave), output,
            (width, height, worldWidth, worldHeight, playerBox) -> candidates(width, height),
            settings, roster, new Knockback(0, 0), WORLD_SIZE, WORLD_SIZE);

    @Test
    void usesSavedNumberForRosterSizeAndSpeedWithoutHealing() {
        tick();

        assertEquals(SAVED_WAVE, roster.requestedWave);
        assertEquals(settings.getEnemiesInWave(SAVED_WAVE), roster.requestedCount);
        assertEquals(SAVED_WAVE, wave.getWaveNumber());
        assertEquals(roster.requestedCount, wave.getActiveEnemies().size());
        assertEquals(SAVED_HEALTH, player.getHealth());
        assertEquals(0, output.latest.getPlayerHealed());
        for (Enemy enemy : wave.getActiveEnemies()) {
            assertEquals("custom-roster-mob", enemy.getTypeId());
            assertEquals(enemy.getMaxHealth(), enemy.getHealth());
            assertEquals(SPEED * settings.getSpeedMultiplier(SAVED_WAVE),
                    enemy.getSpeed(), EPSILON);
        }
    }

    @Test
    void failedPlacementRetainsSavedNumberAndRetriesWithoutPartialWaveOrHealing() {
        blocked = true;
        tick();

        assertFalse(wave.hasStarted());
        assertFalse(wave.isCleared());
        assertEquals(SAVED_WAVE, wave.getWaveNumber());
        assertTrue(wave.getRemainingEnemies().isEmpty());
        assertTrue(output.error.contains("Wave 7 could not start"));
        assertEquals(SAVED_HEALTH, player.getHealth());
        blocked = false;

        tick();

        assertEquals(SAVED_WAVE, wave.getWaveNumber());
        assertEquals(SAVED_HEALTH, player.getHealth());
        assertEquals(0, output.latest.getPlayerHealed());
        assertTrue(wave.isActive());
    }

    @Test
    void clearingRestoredWaveGrantsNormalRewardExactlyOnce() {
        tick();
        for (Enemy enemy : wave.getRemainingEnemies()) {
            enemy.defeat();
        }

        tick();

        assertEquals(SAVED_WAVE + 1, wave.getWaveNumber());
        assertEquals(SAVED_HEALTH + 1, player.getHealth());
        assertEquals(1, output.latest.getPlayerHealed());
        tick();
        assertEquals(SAVED_HEALTH + 1, player.getHealth());
        assertEquals(0, output.latest.getPlayerHealed());
    }

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(0, 0));
    }

    private List<Hitbox> candidates(double width, double height) {
        if (blocked) {
            return List.of(new Hitbox(0, 0, width, height));
        }
        return new EdgeSpawnPositionStrategy(SIZE).proposeCandidates(width, height,
                WORLD_SIZE, WORLD_SIZE, new Hitbox(PLAYER_POSITION, PLAYER_POSITION, SIZE, SIZE));
    }

    /** Records wave selection while supplying a custom registered kind. */
    private static final class RecordingRoster implements WaveRoster {
        private final EnemyKind kind = new EnemyKind("custom-roster-mob", SIZE, SIZE, SPEED,
                MAXIMUM_HEALTH, new ContactBehavior(0, 1));
        private int requestedWave;
        private int requestedCount;

        @Override
        public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
            requestedWave = waveNumber;
            requestedCount = enemyCount;
            return Collections.nCopies(enemyCount, kind);
        }

        @Override
        public List<EnemyKind> getKinds() {
            return List.of(kind);
        }
    }

    /** Records the complete wave result and any placement failure. */
    private static final class RecordingOutput implements GenerateMobWavesOutputBoundary {
        private GenerateMobWavesOutputData latest;
        private String error;

        @Override
        public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
            latest = outputData;
        }

        @Override
        public void prepareFailView(GenerateMobWavesOutputData outputData, String message) {
            latest = outputData;
            error = message;
        }
    }
}
