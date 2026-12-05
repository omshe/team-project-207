package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the health the player regains each time a new wave starts after the first. */
class WaveHealTest {
    private final Shield shield = new Shield();

    private Player player;
    private final EnemyWave wave = new EnemyWave();
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();
    private boolean roomForWaves = true;
    private GenerateMobWavesInteractor interactor;

    @BeforeEach
    void setUp() {
        player = new Player(456, 296, 48, 4, 10);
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
                        return roomForWaves;
                    }

                    @Override
                    public Shield getShield() {
                        return shield;
                    }
                },
                new GenerateMobWavesOutputBoundary() {
                    @Override
                    public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                        outputs.add(outputData);
                    }

                    @Override
                    public void prepareFailView(GenerateMobWavesOutputData outputData,
                                                String message) {
                        outputs.add(outputData);
                    }
                },
                new EdgeSpawnPositionStrategy(16),
                new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 3),
                new SingleKindRoster(new EnemyKind("slime", 56, 34, 0, 1,
                        (enemy, context) -> enemy.standStill())),
                Knockback.none(), 960, 640);
    }

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
    }

    /** Defeats the current wave; the next tick removes it and starts the next one. */
    private void clearWave() {
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.takeDamage(1);
        }
    }

    private GenerateMobWavesOutputData last() {
        return outputs.get(outputs.size() - 1);
    }

    @Test
    void theFirstWaveHealsNothing() {
        player.takeDamage(5);

        tick();

        assertEquals(1, wave.getWaveNumber());
        assertEquals(5, player.getHealth());
        assertEquals(0, last().getPlayerHealed());
    }

    @Test
    void eachLaterWaveHealsThreeAndReportsIt() {
        tick();
        player.takeDamage(6);
        clearWave();

        tick();

        assertEquals(2, wave.getWaveNumber());
        assertEquals(7, player.getHealth());
        assertEquals(3, last().getPlayerHealed());
        tick();
        assertEquals(0, last().getPlayerHealed());
    }

    @Test
    void healingStopsAtMaximumHealth() {
        tick();
        player.takeDamage(1);
        clearWave();

        tick();

        assertEquals(10, player.getHealth());
        assertEquals(1, last().getPlayerHealed());
    }

    @Test
    void playerAtFullHealthHealsNothing() {
        tick();
        clearWave();

        tick();

        assertEquals(10, player.getHealth());
        assertEquals(0, last().getPlayerHealed());
    }

    @Test
    void waveThatCannotStartYetHealsOnlyOnceItDoes() {
        tick();
        player.takeDamage(6);
        clearWave();
        roomForWaves = false;

        tick();
        tick();
        assertEquals(4, player.getHealth());

        roomForWaves = true;
        tick();
        tick();

        assertEquals(2, wave.getWaveNumber());
        assertEquals(7, player.getHealth());
    }

    @Test
    void settingsKeepTheHealAndRejectNegativeOnes() {
        assertEquals(3, new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, 3).getHealPerWave());
        assertEquals(0, new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2).getHealPerWave());
        assertThrows(IllegalArgumentException.class,
                () -> new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, -1));
    }
}
