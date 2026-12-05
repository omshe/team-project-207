package app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.BasicTileType;
import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.TileMap;
import entity.TileType;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.EnemyKind;
import use_case.generate_mob_waves.FlowFieldChase;
import use_case.generate_mob_waves.GenerateMobWavesInputData;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.Knockback;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.WaveRoster;

/** Checks the game's werebear against the map's terrain, wired the way Main wires it. */
class WerebearTerrainTest {
    private static final int TILE = 32;
    private static final int TICKS = 120;

    @Test
    void wallTileBlockingItsSidestepDoesNotLeaveItStuck() {
        TileType floor = new BasicTileType(1, true);
        TileType wall = new BasicTileType(2, false);
        TileType[][] tiles = new TileType[20][30];
        for (TileType[] row : tiles) {
            Arrays.fill(row, floor);
        }
        // One wall tile (x 288 to 320, y 96 to 128) right beside the boss.
        tiles[3][9] = wall;
        TileMap map = new TileMap(tiles, TILE);
        // The player is close, up and to the right, so the boss wants to sidestep right.
        Player player = new Player(308, 20, 48, 4, 10);
        Enemy boss = new Enemy(Main.WEREBEAR, 225, 95.5, 63, 57, 1.3, 25);
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(boss));
        GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(
                new InMemoryEnemyWaveDataAccessObject(player, wave, map),
                new EnemyWavePresenter(new EnemyWaveViewModel()),
                new RandomEdgeSpawnPositionStrategy(new Random(1), 16, 64, 192, 200),
                new MobWaveSettings(1, 56, 34, 1.8, 2, 32, 1, 10),
                onlyTheWerebear(), new Knockback(32, 12),
                new FlowFieldChase(TILE, map.getWidthInPixels(), map.getHeightInPixels()),
                map.getWidthInPixels(), map.getHeightInPixels());

        for (int tick = 0; tick < TICKS; tick++) {
            interactor.execute(new GenerateMobWavesInputData(0, 0));
        }

        assertTrue(boss.getX() != 225 || boss.getY() != 95.5, "the werebear moved");
        assertTrue(player.getHealth() < 10, "the werebear reached the player");
    }

    private static WaveRoster onlyTheWerebear() {
        EnemyKind werebear = Main.createWerebear();
        return new WaveRoster() {
            @Override
            public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
                return List.of(werebear);
            }

            @Override
            public List<EnemyKind> getKinds() {
                return List.of(werebear);
            }
        };
    }
}
