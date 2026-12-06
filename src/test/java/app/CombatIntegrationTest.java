package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileMapDataAccessObject;
import data_access.InMemoryCastSpellDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.CrystalBurstSpell;
import entity.Enemy;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import entity.Projectile;
import entity.TileMap;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GamePresenter;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInputData;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.CastSpellOutputData;
import use_case.cast_spell.UpdateProjectilesInteractor;
import use_case.generate_mob_waves.EdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.GenerateMobWavesInputData;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.MobCombatSettings;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.update_game.UpdateGameInputData;
import use_case.update_game.UpdateGameInteractor;

/**
 * Plays the player and the mob wave together on the real {@code level1.txt} arena with the
 * game's combat numbers: 10 player health, 1-health slimes that deal 1 damage at most once a
 * second each. Ticks run in the game loop's order: the player first, then the mobs.
 */
class CombatIntegrationTest {
    private static final int TICKS_PER_SECOND = 60;

    private Player player;
    private EnemyWave wave;
    private GameViewModel gameView;
    private UpdateGameInteractor updateGame;
    private GenerateMobWavesInteractor mobWaves;

    @BeforeEach
    void setUp() throws Exception {
        final TileMap terrain = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("level1.txt");
        player = new Player(456, 296, 48, 4, 10);
        wave = new EnemyWave();
        gameView = new GameViewModel(new GameState(456, 296, 48, PlayerAnimation.IDLE, false, 0,
                10, 10));
        updateGame = new UpdateGameInteractor(player, () -> terrain, 960, 640,
                new GamePresenter(gameView));
        mobWaves = new GenerateMobWavesInteractor(
                new InMemoryEnemyWaveDataAccessObject(player, wave, terrain),
                new EnemyWavePresenter(new EnemyWaveViewModel()),
                new EdgeSpawnPositionStrategy(16),
                new MobWaveSettings(3, 56, 34, 2, 2, 32, 1, 10),
                new MobCombatSettings(1, 1, TICKS_PER_SECOND, 32, 12), 960, 640);
    }

    private void tick(int moveX) {
        updateGame.execute(new UpdateGameInputData(moveX, 0));
        mobWaves.execute(new GenerateMobWavesInputData(moveX, 0));
    }

    @Test
    void surroundedPlayerLosesAtMostOneHealthPerSlimePerSecondUntilDefeated() {
        tick(1);
        List<Integer> healthEachSecond = new ArrayList<>();
        int ticks = 0;
        while (player.isAlive() && ticks < 120 * TICKS_PER_SECOND) {
            tick(0);
            ticks = ticks + 1;
            if (ticks % TICKS_PER_SECOND == 0) {
                healthEachSecond.add(player.getHealth());
            }
        }

        assertFalse(player.isAlive(), "three slimes should defeat a still player");
        assertEquals(0, player.getHealth());
        int previous = 10;
        for (int health : healthEachSecond) {
            assertTrue(previous - health <= 3, "more than one hit per slime in a second");
            previous = health;
        }
    }

    @Test
    void hitPushesThePlayerOneTileAwayWhileItPlaysTheHurtAnimation() {
        tick(1);
        while (player.getHealth() == 10) {
            tick(0);
        }
        assertTrue(player.isStunned());
        final double hitX = player.getX();
        final double hitY = player.getY();

        tick(0);
        assertEquals(PlayerAnimation.HURT, gameView.getState().getPlayerAnimation());
        for (int ticks = 1; ticks < 12; ticks++) {
            tick(0);
        }

        assertFalse(player.isStunned());
        double pushed = Math.hypot(player.getX() - hitX, player.getY() - hitY);
        assertEquals(32, pushed, 1e-6);
    }

    @Test
    void fireballInFlightFreezesWhenThePlayerIsDefeated() {
        ProjectileConfiguration configuration = Main.createProjectileConfiguration(
                new FireballSpell(), new CrystalBurstSpell());
        InMemoryCastSpellDataAccessObject spells =
                new InMemoryCastSpellDataAccessObject(player, wave);
        CastSpellOutputBoundary ignoreCasts = new CastSpellOutputBoundary() {
            @Override
            public void prepareSuccessView(CastSpellOutputData outputData) {
            }

            @Override
            public void prepareFailView(String errorMessage) {
            }
        };
        final UpdateProjectilesInteractor flight = new UpdateProjectilesInteractor(spells,
                outputData -> {}, 960, 640, configuration.getImpactBehaviors());
        tick(1);
        tick(0);
        Enemy target = wave.getActiveEnemies().get(0);
        new CastSpellInteractor(spells, ignoreCasts, configuration.getCastDefinitions())
                .execute(new CastSpellInputData("fireball", target.getHitbox().getCenterX(),
                        target.getHitbox().getCenterY()));
        flight.execute();
        Projectile fireball = spells.getProjectiles().get(0);
        final double fireballLeft = fireball.getX();

        player.takeDamage(player.getHealth());
        for (int ticks = 0; ticks < 300; ticks++) {
            tick(0);
            flight.execute();
        }

        assertEquals(fireballLeft, fireball.getX());
        assertEquals(1, spells.getProjectiles().size());
        for (Enemy slime : wave.getActiveEnemies()) {
            assertEquals(1, slime.getHealth());
        }
    }

    @Test
    void crystalShardsFlyThroughTheEnemyTheCoreHitAndStrikeTheOneBehindIt() {
        ProjectileConfiguration configuration = Main.createProjectileConfiguration(
                new FireballSpell(), new CrystalBurstSpell());
        EnemyWave targets = new EnemyWave();
        Enemy brute = new Enemy(400, 299, 50, 42, 0, 5);
        Enemy behind = new Enemy(520, 303, 56, 34, 0, 1);
        targets.startNextWave(List.of(brute, behind));
        InMemoryCastSpellDataAccessObject spells =
                new InMemoryCastSpellDataAccessObject(new Player(100, 296, 48, 4, 10), targets);
        new CastSpellInteractor(spells, new CastSpellOutputBoundary() {
            @Override
            public void prepareSuccessView(CastSpellOutputData outputData) {
            }

            @Override
            public void prepareFailView(String errorMessage) {
            }
        }, configuration.getCastDefinitions())
                .execute(new CastSpellInputData("crystal_burst", 425, 320));
        UpdateProjectilesInteractor flight = new UpdateProjectilesInteractor(spells,
                outputData -> {}, 960, 640, configuration.getImpactBehaviors());

        for (int ticks = 0; ticks < 120; ticks++) {
            flight.execute();
        }

        // Only the core's 3 damage reaches the 5-health brute; a shard reaches the slime.
        assertEquals(2, brute.getHealth());
        assertTrue(behind.isDefeated());
    }

    @Test
    void defeatShowsOnTheGameStateAndFreezesPlayerAndSlimes() {
        tick(1);
        while (player.isAlive()) {
            tick(0);
        }
        tick(0);
        final double playerLeft = player.getX();
        List<Double> slimeLefts = new ArrayList<>();
        for (Enemy slime : wave.getActiveEnemies()) {
            slimeLefts.add(slime.getX());
        }

        for (int ticks = 0; ticks < 30; ticks++) {
            tick(1);
        }

        assertTrue(gameView.getState().isPlayerDefeated());
        assertEquals(0, gameView.getState().getPlayerHealth());
        assertEquals(playerLeft, player.getX());
        for (int index = 0; index < slimeLefts.size(); index++) {
            assertEquals(slimeLefts.get(index), wave.getActiveEnemies().get(index).getX());
        }
    }
}
