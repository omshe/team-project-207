package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileMapDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.DirtTileType;
import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.TileMap;
import entity.TileTypeRegistry;
import entity.WaterTileType;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.EdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.FlowFieldChase;
import use_case.generate_mob_waves.GenerateMobWavesInputData;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.StandableArea;

/**
 * Runs mob waves on the real {@code level1.txt} arena with the game's real numbers (56 x 34
 * slimes, speed 2, 2 px spacing), checking the rules that must hold on every tick.
 */
class MobWaveArenaIntegrationTest {
    private static final int TILE_SIZE = 32;
    private static final double SPACING = 2;
    private static final int DEFEAT_TICKS = 32;

    private TileMap terrain;
    private InMemoryEnemyWaveDataAccessObject dataAccess;
    private Player player;
    private EnemyWave wave;
    private GenerateMobWavesInteractor interactor;

    @BeforeEach
    void setUp() throws Exception {
        terrain = new FileMapDataAccessObject(new TileTypeRegistry(
                List.of(new WaterTileType(), new DirtTileType())), TILE_SIZE).load("level1.txt");
        player = new Player(336, 216, 48, 4);
        setUpWithPlayer();
    }

    private void setUpWithPlayer() {
        wave = new EnemyWave();
        dataAccess = new InMemoryEnemyWaveDataAccessObject(player, wave, terrain);
        interactor = new GenerateMobWavesInteractor(dataAccess,
                new EnemyWavePresenter(new EnemyWaveViewModel()),
                new EdgeSpawnPositionStrategy(16),
                new MobWaveSettings(3, 56, 34, 2, SPACING, DEFEAT_TICKS, 1, 100), 960, 640);
    }

    private Hitbox playerHitbox() {
        return new Hitbox(player.getX(), player.getY(), player.getSize(), player.getSize());
    }

    /**
     * Checks every per-tick rule: on land, inside the world, not stacked. The player may walk
     * into a slime (player movement ignores enemies), so the no-overlap-with-player rule is
     * only checked when the player stands still.
     */
    private void assertRulesHold(int tick, boolean playerStill) {
        List<Enemy> living = wave.getActiveEnemies();
        for (int first = 0; first < living.size(); first++) {
            Hitbox box = living.get(first).getHitbox();
            assertTrue(dataAccess.isWalkable(box), "on water at tick " + tick);
            assertTrue(box.isInsideWorld(960, 640), "left the world at tick " + tick);
            if (playerStill) {
                assertFalse(box.overlaps(playerHitbox()), "walked into the player at tick " + tick);
            }
            for (int second = first + 1; second < living.size(); second++) {
                assertTrue(box.separationFrom(living.get(second).getHitbox())
                        >= SPACING - 1e-6, "slimes stacked at tick " + tick);
            }
        }
    }

    @Test
    void slimesSurroundStillPlayerWithoutStackingOrEnteringWater() {
        player = new Player(456, 296, 48, 4);
        setUpWithPlayer();
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        for (int tick = 0; tick < 1200; tick++) {
            interactor.execute(new GenerateMobWavesInputData(0, 0));
            assertRulesHold(tick, true);
        }
        for (Enemy enemy : wave.getActiveEnemies()) {
            assertTrue(enemy.getHitbox().touches(playerHitbox()));
        }
    }

    @Test
    void slimesKeepTheRulesWhileThePlayerRunsLaps() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        // The player runs square laps through the arena's open middle; enemies keep chasing.
        int[][] legs = {{1, 0, 60}, {0, 1, 40}, {-1, 0, 60}, {0, -1, 40}};
        int tick = 0;
        for (int lap = 0; lap < 10; lap++) {
            for (int[] leg : legs) {
                for (int step = 0; step < leg[2]; step++) {
                    player.move(leg[0], leg[1], terrain);
                    interactor.execute(new GenerateMobWavesInputData(leg[0], leg[1]));
                    assertRulesHold(tick, false);
                    tick = tick + 1;
                }
            }
        }
    }

    @Test
    void defeatedWaveFadesForTheDeathAnimationThenNextOneSpawnsOnLand() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.defeat();
        }
        for (int tick = 1; tick < DEFEAT_TICKS; tick++) {
            interactor.execute(new GenerateMobWavesInputData(0, 0));
            assertEquals(1, wave.getWaveNumber());
            assertEquals(3, wave.getDefeatedEnemies().size());
        }
        interactor.execute(new GenerateMobWavesInputData(0, 0));
        assertEquals(2, wave.getWaveNumber());
        assertEquals(4, wave.getActiveEnemies().size(), "wave 2 has one more slime");
        assertRulesHold(0, true);
    }

    /** Chases a still target with one 56 x 34 slime on the real terrain. */
    private int ticksToReach(Hitbox target, double startX, double startY, int maxTicks) {
        Enemy slime = new Enemy(startX, startY, 56, 34, 2);
        for (int tick = 0; tick < maxTicks; tick++) {
            if (slime.getHitbox().touches(target)) {
                return tick;
            }
            slime.pursue(target, (current, next) -> next.isInsideWorld(960, 640)
                    && dataAccess.isWalkable(next));
        }
        return -1;
    }

    @Test
    void slimeRoundsTheUpperRightLakeInsteadOfJitteringAtItsCorner() {
        // Regression (Codex review, 2026-11-23): this slime used to oscillate near (833, 245)
        // forever, though there is an open route above the lake.
        assertTrue(ticksToReach(new Hitbox(650, 50, 48, 48), 888, 303, 2000) >= 0);
    }

    @Test
    void fromEverySpawnSpotSlimeReachesEveryReachablePlayerSpot() {
        double[][] spawns = {{16, 303}, {888, 303}, {452, 16}, {452, 590},
            {16, 16}, {888, 16}, {16, 590}, {888, 590}};
        int cases = 0;
        for (int playerX = 0; playerX <= 912; playerX += 32) {
            for (int playerY = 0; playerY <= 592; playerY += 32) {
                Hitbox target = new Hitbox(playerX, playerY, 48, 48);
                if (!dataAccess.isWalkable(target)) {
                    continue;
                }
                for (double[] spawn : spawns) {
                    if (new Hitbox(spawn[0], spawn[1], 56, 34).touches(target)) {
                        continue;
                    }
                    cases = cases + 1;
                    assertTrue(ticksToReach(target, spawn[0], spawn[1], 4000) >= 0,
                            "stuck: player " + playerX + "," + playerY + " spawn "
                                    + spawn[0] + "," + spawn[1]);
                }
            }
        }
        assertTrue(cases > 3000);
    }

    @Test
    void twentyGrowingWavesAllSpawnOnLandAndKeepTheRules() {
        player = new Player(456, 296, 48, 4);
        setUpWithPlayer();
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        for (int waveNumber = 1; waveNumber <= 20; waveNumber++) {
            assertEquals(waveNumber, wave.getWaveNumber());
            assertEquals(2 + waveNumber, wave.getActiveEnemies().size());
            for (int tick = 0; tick < 120; tick++) {
                interactor.execute(new GenerateMobWavesInputData(0, 0));
                assertRulesHold(tick, true);
            }
            for (Enemy enemy : wave.getActiveEnemies()) {
                enemy.defeat();
            }
            for (int tick = 0; tick < DEFEAT_TICKS; tick++) {
                interactor.execute(new GenerateMobWavesInputData(0, 0));
            }
        }
    }

    @Test
    void dungeonWavesUpToTheCapFitOnWalkableGroundAcrossTheWorld() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("dungeon1.txt");
        double farthestRight = 0;
        double farthestBottom = 0;
        for (int seed = 0; seed < 5; seed++) {
            InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt", dungeon);
            EnemyWaveController controller = Main.createWaveController(session, dungeon,
                    new EnemyWaveViewModel(), 0, new Random(seed),
                    Main.createWaveRoster(new Random(seed)));
            EnemyWave dungeonWave = session.getEnemyWave();
            for (int number = 1; number <= 8; number++) {
                // A blocked set of candidates retries on a later tick, just as in the game.
                for (int tick = 0; tick < 60 && dungeonWave.getWaveNumber() < number; tick++) {
                    controller.tick(false, false, false, true);
                }
                assertEquals(number, dungeonWave.getWaveNumber(), "seed " + seed);
                List<Enemy> enemies = dungeonWave.getActiveEnemies();
                assertEquals(number + 2, enemies.size());
                for (Enemy enemy : enemies) {
                    Hitbox box = enemy.getHitbox();
                    assertTrue(session.isWalkable(box));
                    assertTrue(box.isInsideWorld(dungeon.getWidthInPixels(),
                            dungeon.getHeightInPixels()));
                    farthestRight = Math.max(farthestRight, box.getRight());
                    farthestBottom = Math.max(farthestBottom, box.getBottom());
                    enemy.defeat();
                }
            }
        }
        assertTrue(farthestRight > 960);
        assertTrue(farthestBottom > 640);
    }

    @Test
    void dungeonWavesSpawnJustOffScreenAroundThePlayer() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("dungeon1.txt");
        for (int seed = 0; seed < 10; seed++) {
            InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt", dungeon);
            EnemyWaveController controller = Main.createWaveController(session, dungeon,
                    new EnemyWaveViewModel(), 0, new Random(seed),
                    Main.createWaveRoster(new Random(seed)));
            controller.tick(false, false, false, true);
            Player start = session.getPlayer();
            Hitbox view = new Hitbox(start.getX() + 24 - 480, start.getY() + 24 - 320, 960, 640);
            for (Enemy enemy : session.getEnemyWave().getActiveEnemies()) {
                double gap = enemy.getHitbox().separationFrom(view);
                // Out of view, but no more than five tiles past its edge.
                assertTrue(gap >= TILE_SIZE - 1e-6, "seed " + seed + " spawned on screen");
                assertTrue(gap <= 5 * TILE_SIZE + 1e-6, "seed " + seed + " spawned far away");
                assertTrue(session.isWalkable(enemy.getHitbox()));
            }
        }
    }

    @Test
    void slimeFindsItsWayToThePlayerFromAnywhereNearbyInTheDungeon() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("dungeon1.txt");
        InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt", dungeon);
        double worldWidth = dungeon.getWidthInPixels();
        double worldHeight = dungeon.getHeightInPixels();
        StandableArea terrain = area -> area.isInsideWorld(worldWidth, worldHeight)
                && session.isWalkable(area);
        Player start = session.getPlayer();
        Hitbox target = new Hitbox(start.getX(), start.getY(), start.getSize(), start.getSize());
        boolean[][] connected = tilesConnectedTo(target, terrain, dungeon);

        int startColumn = (int) (start.getX() / TILE_SIZE);
        int startRow = (int) (start.getY() / TILE_SIZE);
        int cases = 0;
        for (int column = startColumn - 25; column <= startColumn + 25; column += 3) {
            for (int row = startRow - 25; row <= startRow + 25; row += 3) {
                if (column < 0 || row < 0 || column >= connected.length
                        || row >= connected[0].length || !connected[column][row]) {
                    continue;
                }
                Enemy slime = new Enemy(column * TILE_SIZE, row * TILE_SIZE, 56, 34, 1.8);
                FlowFieldChase chase = new FlowFieldChase(TILE_SIZE, worldWidth, worldHeight);
                int tick = 0;
                while (!slime.getHitbox().touches(target) && tick < 4000) {
                    chase.chase(slime, target, (current, next) -> terrain.isStandable(next),
                            terrain);
                    tick = tick + 1;
                }
                assertTrue(slime.getHitbox().touches(target),
                        "stuck: spawned at tile " + column + "," + row + ", ended at "
                                + slime.getX() + "," + slime.getY());
                cases = cases + 1;
            }
        }
        assertTrue(cases > 100, "only " + cases + " spawn spots checked");
    }

    /** The dungeon's map-only standing rule: inside the world and on walkable ground. */
    private static StandableArea dungeonTerrain() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("dungeon1.txt");
        InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt", dungeon);
        double worldWidth = dungeon.getWidthInPixels();
        double worldHeight = dungeon.getHeightInPixels();
        return area -> area.isInsideWorld(worldWidth, worldHeight) && session.isWalkable(area);
    }

    private static FlowFieldChase dungeonChase() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE)
                .load("dungeon1.txt");
        return new FlowFieldChase(TILE_SIZE, dungeon.getWidthInPixels(),
                dungeon.getHeightInPixels());
    }

    /**
     * Chases a still player with a lone 56 x 34 dungeon slime, checking every tick that it stays
     * on walkable ground and out of the player.
     *
     * @return the ticks it took to touch the player, or -1 if it never did
     */
    private static int dungeonSlimeTicksToReach(FlowFieldChase chase, StandableArea terrain,
                                                double slimeX, double slimeY, Hitbox target,
                                                int maxTicks) {
        Enemy slime = new Enemy(slimeX, slimeY, 56, 34, 1.8);
        for (int tick = 0; tick < maxTicks; tick++) {
            if (slime.getHitbox().touches(target)) {
                return tick;
            }
            chase.chase(slime, target, (current, next) -> terrain.isStandable(next), terrain);
            assertTrue(terrain.isStandable(slime.getHitbox()), "off the ground at tick " + tick);
            assertFalse(slime.getHitbox().overlaps(target), "inside the player at tick " + tick);
        }
        if (slime.getHitbox().touches(target)) {
            return maxTicks;
        }
        return -1;
    }

    /** Chases a lone dungeon slime at a still player; returns whether it ever touches them. */
    private static boolean dungeonSlimeReaches(double slimeX, double slimeY, double playerX,
                                               double playerY, int maxTicks) throws Exception {
        Hitbox target = new Hitbox(playerX + 480, playerY + 320, 48, 48);
        return dungeonSlimeTicksToReach(dungeonChase(), dungeonTerrain(),
                slimeX + 480, slimeY + 320, target, maxTicks) >= 0;
    }

    @Test
    void slimeBetweenTilesDoesNotCutThroughWallCornersToItsNextTile() throws Exception {
        // Regression (Codex review, 2026-11-30): the slime picked a diagonal tile past a wall
        // corner and stayed stuck near (2343, 509).
        assertTrue(dungeonSlimeReaches(2336, 480, 2208, 512, 3000));
    }

    @Test
    void slimeCloseEnoughToTouchClosesTheLastFractionOfPixel() throws Exception {
        // Regression (Codex review, 2026-11-30): a whole route step would overlap the player,
        // so the slime stood 0.6 px away for ever instead of shortening the step.
        assertTrue(dungeonSlimeReaches(2199.4, 1088, 2256, 1044, 600));
    }

    @Test
    void slimeDoesNotAimForTilesWhereWallCornersBlockThePlayer() throws Exception {
        // Regression (#43): this tile is within half a tile of the player, but a wall corner
        // blocks the last step, so the slime rocked between two spots for ever.
        assertTrue(dungeonSlimeReaches(2560, 1536, 2496, 1569, 2000));
    }

    @Test
    void reusedRoutesStayRightWhenThePlayerMovesWithinOneTile() throws Exception {
        // Regression (#44): routes were only redone when the player changed tile, but which
        // tiles count as next to the player can change within one tile.
        StandableArea terrain = dungeonTerrain();
        FlowFieldChase reused = dungeonChase();
        reused.chase(new Enemy(3040, 1792, 56, 34, 1.8), new Hitbox(2992, 1889, 48, 48),
                (current, next) -> terrain.isStandable(next), terrain);
        Hitbox moved = new Hitbox(2976, 1919, 48, 48);
        int fresh = dungeonSlimeTicksToReach(dungeonChase(), terrain, 3040, 1856, moved, 2000);
        int afterReuse = dungeonSlimeTicksToReach(reused, terrain, 3040, 1856, moved, 2000);
        assertTrue(fresh >= 0, "a fresh route never reached the player");
        assertEquals(fresh, afterReuse);
    }

    /**
     * Independently works out where a 56 x 34 slime could stand with its corner on a tile
     * corner and still walk (tile by tile) to within half a tile of the target.
     */
    private static boolean[][] tilesConnectedTo(Hitbox target, StandableArea terrain,
                                                TileMap map) {
        int columns = map.getColumnCount();
        int rows = map.getRowCount();
        boolean[][] connected = new boolean[columns][rows];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < rows; row++) {
                Hitbox box = new Hitbox(column * TILE_SIZE, row * TILE_SIZE, 56, 34);
                if (terrain.isStandable(box) && box.separationFrom(target) <= TILE_SIZE / 2.0) {
                    connected[column][row] = true;
                    queue.add(new int[] {column, row});
                }
            }
        }
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] step : steps) {
                int column = cell[0] + step[0];
                int row = cell[1] + step[1];
                if (column >= 0 && row >= 0 && column < columns && row < rows
                        && !connected[column][row] && terrain.isStandable(new Hitbox(
                                column * TILE_SIZE, row * TILE_SIZE, 56, 34))) {
                    connected[column][row] = true;
                    queue.add(new int[] {column, row});
                }
            }
        }
        return connected;
    }

    @Test
    void randomOutskirtsWavesUpToTheCapSpawnApartOnLandForManySeeds() {
        for (long seed = 0; seed < 25; seed++) {
            player = new Player(456, 296, 48, 4);
            wave = new EnemyWave();
            dataAccess = new InMemoryEnemyWaveDataAccessObject(player, wave, terrain);
            interactor = new GenerateMobWavesInteractor(dataAccess,
                    new EnemyWavePresenter(new EnemyWaveViewModel()),
                    new RandomEdgeSpawnPositionStrategy(new Random(seed), 16, 64, 192, 200),
                    new MobWaveSettings(3, 56, 34, 2, SPACING, 0, 1, 10), 960, 640);
            interactor.execute(new GenerateMobWavesInputData(1, 0));
            for (int waveNumber = 1; waveNumber <= 10; waveNumber++) {
                assertEquals(waveNumber, wave.getWaveNumber(), "seed " + seed);
                assertEquals(Math.min(2 + waveNumber, 10), wave.getActiveEnemies().size());
                assertRulesHold(waveNumber, true);
                for (Enemy enemy : wave.getActiveEnemies()) {
                    enemy.defeat();
                }
                interactor.execute(new GenerateMobWavesInputData(0, 0));
            }
        }
    }
}
