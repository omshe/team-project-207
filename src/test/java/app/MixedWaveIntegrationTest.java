package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileMapDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.TileMap;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.GenerateMobWavesInputData;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.Knockback;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import view.EnemySprite;

/**
 * Runs the game's real wave line-up (slimes, skeleton archers and armored orcs, with the numbers
 * from {@link Main}) on the real {@code level1.txt} arena.
 */
class MixedWaveIntegrationTest {
    private TileMap terrain;
    private Player player;
    private EnemyWave wave;
    private InMemoryEnemyWaveDataAccessObject dataAccess;
    private GenerateMobWavesInteractor interactor;

    @BeforeEach
    void setUp() throws Exception {
        terrain = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("level1.txt");
        setUp(new Player(456, 296, 48, 4, 10));
    }

    private void setUp(Player newPlayer) {
        player = newPlayer;
        wave = new EnemyWave();
        dataAccess = new InMemoryEnemyWaveDataAccessObject(player, wave, terrain);
        interactor = new GenerateMobWavesInteractor(dataAccess,
                new EnemyWavePresenter(new EnemyWaveViewModel()),
                new RandomEdgeSpawnPositionStrategy(new Random(11), 16, 64, 192, 200),
                new MobWaveSettings(3, 56, 34, 1.8, 2, 32, 1, 10),
                Main.createWaveRoster(new Random(11)), new Knockback(32, 12), 960, 640);
    }

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(0, 0));
    }

    private Map<String, Integer> countTypes() {
        Map<String, Integer> counts = new HashMap<>();
        for (Enemy enemy : wave.getActiveEnemies()) {
            counts.merge(enemy.getTypeId(), 1, (first, second) -> first + second);
        }
        return counts;
    }

    /** Defeats the current wave and ticks until the next one has started. */
    private void clearWave() {
        int current = wave.getWaveNumber();
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.takeDamage(enemy.getMaxHealth());
        }
        int ticks = 0;
        while (wave.getWaveNumber() == current && ticks < 1000) {
            tick();
            ticks = ticks + 1;
        }
    }

    @Test
    void firstThreeWavesIntroduceArchersThenOrcs() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        assertEquals(Map.of(Main.SLIME, 3), countTypes());

        clearWave();
        assertEquals(Map.of(Main.SLIME, 3, Main.ARCHER, 1), countTypes());

        clearWave();
        assertEquals(Map.of(Main.SLIME, 3, Main.ARCHER, 1, Main.ORC, 1), countTypes());
    }

    @Test
    void mixedWaveStaysOnLandApartWhileArchersShootAndTheOrcSwings() {
        // A very tough player, so every kind of mob gets time to act.
        player = new Player(456, 296, 48, 4, 1000);
        setUp(player);
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        clearWave();
        clearWave();
        boolean arrowsFlew = false;
        boolean orcSwung = false;
        for (int ticks = 0; ticks < 60 * 30; ticks++) {
            player.move(0, 0, terrain);
            tick();
            arrowsFlew = arrowsFlew || !wave.getEnemyProjectiles().isEmpty();
            List<Enemy> living = wave.getActiveEnemies();
            for (int first = 0; first < living.size(); first++) {
                Enemy mob = living.get(first);
                orcSwung = orcSwung || (mob.getTypeId().equals(Main.ORC) && mob.isAttacking());
                Hitbox box = mob.getHitbox();
                assertTrue(dataAccess.isWalkable(box), "on water at tick " + ticks);
                assertTrue(box.isInsideWorld(960, 640), "left the world at tick " + ticks);
                for (int second = first + 1; second < living.size(); second++) {
                    assertTrue(box.separationFrom(living.get(second).getHitbox()) >= 2 - 1e-6,
                            "mobs stacked at tick " + ticks);
                }
            }
        }

        assertTrue(arrowsFlew, "the archer should have shot");
        assertTrue(orcSwung, "the orc should have swung");
        assertTrue(player.getHealth() < 1000);
    }

    @Test
    void stillPlayerFallsToTheThirdWave() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        clearWave();
        clearWave();
        int ticks = 0;
        while (player.isAlive() && ticks < 60 * 60) {
            player.move(0, 0, terrain);
            tick();
            ticks = ticks + 1;
        }

        assertFalse(player.isAlive());
    }

    @Test
    void attackTimingMatchesTheArtwork() {
        Map<String, EnemySprite> sprites = Main.createMobSprites();

        assertEquals(Main.ORC_SWING_TICKS, sprites.get(Main.ORC).getAttackAnimationTicks());
        assertEquals(Main.ARCHER_SHOT_TICKS,
                sprites.get(Main.ARCHER).getAttackAnimationTicks());
        assertTrue(Main.ORC_STRIKE_TICKS < Main.ORC_SWING_TICKS);
        assertTrue(Main.ARCHER_RELEASE_TICKS < Main.ARCHER_SHOT_TICKS);
        assertEquals(4, sprites.size());
    }

    @Test
    void werebearMovesMatchTheirArtwork() {
        EnemySprite werebear = Main.createMobSprites().get(Main.WEREBEAR);

        assertEquals(Main.SWIPE_TICKS, werebear.getAttackAnimationTicks(Main.WEREBEAR_SWIPE));
        assertEquals(Main.COMBO_TICKS, werebear.getAttackAnimationTicks(Main.WEREBEAR_COMBO));
        assertEquals(Main.SLAM_TICKS, werebear.getAttackAnimationTicks(Main.WEREBEAR_SLAM));
        assertEquals(Main.ROAR_TICKS, werebear.getAttackAnimationTicks(Main.WEREBEAR_ROAR));
        assertTrue(werebear.getAttackAnimationTicks(Main.WEREBEAR_LEAP) > 0);
        // Each blow lands on the frame where the art shows it: frames 5, 4 and 9, and 5.
        int frame = Main.WEREBEAR_TICKS_PER_FRAME;
        assertEquals(5 * frame, Main.SWIPE_STRIKE_TICKS);
        assertEquals(4 * frame, Main.COMBO_FIRST_STRIKE_TICKS);
        assertEquals(9 * frame, Main.COMBO_SECOND_STRIKE_TICKS);
        assertEquals(5 * frame, Main.SLAM_STRIKE_TICKS);
    }

    @Test
    void everyMobHasHurtAnimation() {
        for (EnemySprite sprite : Main.createMobSprites().values()) {
            assertTrue(sprite.getHurtAnimationTicks() > 0);
        }
    }
}
