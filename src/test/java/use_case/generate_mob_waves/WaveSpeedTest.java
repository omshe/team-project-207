package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks that mobs get faster with every wave after the first, up to a cap. */
class WaveSpeedTest {
    private final Shield shield = new Shield();

    private static final double TOLERANCE = 1e-9;
    private static final double BASE_SPEED = 2;
    // 10% faster per wave, at most 25% faster: waves 1, 2, 3 and 4+ move at 2, 2.2, 2.4 and 2.5.
    private static final double GAIN_PER_WAVE = 0.10;
    private static final double MAX_GAIN = 0.25;

    private final EnemyWave wave = new EnemyWave();
    private GenerateMobWavesInteractor interactor;

    @BeforeEach
    void setUp() {
        Player player = new Player(456, 296, 48, 4, 10);
        interactor = new GenerateMobWavesInteractor(
                new GenerateMobWavesDataAccessInterface() {
                    @Override
                    public Player getPlayer() {
                        return player;
                    }

                    @Override
                    public EnemyWave getEnemyWave() {
                        return wave;
                    }

                    @Override
                    public boolean isWalkable(Hitbox area) {
                        return true;
                    }

                    @Override
                    public Shield getShield() {
                        return shield;
                    }
                },
                new GenerateMobWavesOutputBoundary() {
                    @Override
                    public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                        // This test checks the wave itself, not what is presented.
                    }

                    @Override
                    public void prepareFailView(GenerateMobWavesOutputData outputData,
                                                String message) {
                        // Every area is walkable, so no wave fails to start.
                    }
                },
                new EdgeSpawnPositionStrategy(16),
                new MobWaveSettings(2, 56, 34, BASE_SPEED, 2, 0, 0, 2, 0, GAIN_PER_WAVE,
                        MAX_GAIN),
                new SingleKindRoster(new EnemyKind("slime", 56, 34, BASE_SPEED, 1,
                        (enemy, context) -> enemy.standStill())),
                Knockback.none(), 960, 640);
    }

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
    }

    /** Defeats the current wave and ticks once, which removes it and starts the next one. */
    private void advanceToNextWave() {
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.takeDamage(1);
        }
        tick();
    }

    private void assertEveryMobMovesAt(double expectedSpeed) {
        for (Enemy enemy : wave.getActiveEnemies()) {
            assertEquals(expectedSpeed, enemy.getSpeed(), TOLERANCE);
        }
    }

    @Test
    void firstWaveMovesAtBaseSpeed() {
        tick();

        assertEquals(1, wave.getWaveNumber());
        assertEveryMobMovesAt(BASE_SPEED);
    }

    @Test
    void eachLaterWaveIsFasterUntilTheCap() {
        tick();
        advanceToNextWave();
        assertEquals(2, wave.getWaveNumber());
        assertEveryMobMovesAt(2.2);

        advanceToNextWave();
        assertEveryMobMovesAt(2.4);

        advanceToNextWave();
        assertEquals(4, wave.getWaveNumber());
        assertEveryMobMovesAt(2.5);

        advanceToNextWave();
        assertEveryMobMovesAt(2.5);
    }

    @Test
    void multiplierStartsAtOneAndStopsAtTheCap() {
        MobWaveSettings settings = new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 0, 0.03, 0.30);

        assertEquals(1, settings.getSpeedMultiplier(1), TOLERANCE);
        assertEquals(1.12, settings.getSpeedMultiplier(5), TOLERANCE);
        assertEquals(1.30, settings.getSpeedMultiplier(11), TOLERANCE);
        assertEquals(1.30, settings.getSpeedMultiplier(Integer.MAX_VALUE), TOLERANCE);
    }

    @Test
    void shorterConstructorsKeepEveryWaveAtBaseSpeed() {
        MobWaveSettings settings = new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 3);

        assertEquals(1, settings.getSpeedMultiplier(1), TOLERANCE);
        assertEquals(1, settings.getSpeedMultiplier(50), TOLERANCE);
    }

    @Test
    void multiplierRejectsWavesBeforeTheFirst() {
        MobWaveSettings settings = new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 0, 0.03, 0.30);

        assertThrows(IllegalArgumentException.class, () -> settings.getSpeedMultiplier(0));
    }

    @Test
    void settingsRejectNegativeOrNonFiniteGains() {
        assertThrows(IllegalArgumentException.class,
                () -> new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 0, -0.01, 0.30));
        assertThrows(IllegalArgumentException.class,
                () -> new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 0, 0.03, -0.01));
        assertThrows(IllegalArgumentException.class,
                () -> new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 0, Double.NaN, 0.30));
        assertThrows(IllegalArgumentException.class, () -> new MobWaveSettings(2, 56, 34, 0, 2,
                0, 0, 2, 0, 0.03, Double.POSITIVE_INFINITY));
    }
}
