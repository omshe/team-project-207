package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.FileMapDataAccessObject;
import data_access.InMemoryCastSpellDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import data_access.InMemoryUpdateGameDataAccessObject;
import entity.CrystalBurstSpell;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Hitbox;
import entity.Player;
import entity.TileMap;
import interface_adapter.camera.CameraViewport;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.cast_spell.CastSpellPresenter;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.ProjectileDisplayData;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GameController;
import interface_adapter.game.GamePresenter;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.TerminalImpactBehavior;
import use_case.cast_spell.UpdateProjectilesInteractor;
import use_case.generate_mob_waves.EdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.load_map.MapLoadingException;
import use_case.update_game.UpdateGameInteractor;
import view.ArrowSprite;
import view.EnemyHealthBar;
import view.EnemyWaveLayer;
import view.FireballSprite;
import view.GamePanel;
import view.HealEffectSprite;
import view.KeyboardInput;
import view.MapLayer;
import view.MouseCastInput;
import view.PlayerHealthHud;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.SlimeSprite;

/** Exercises movement, wizard rendering, mob waves and casting over the production map. */
class MapMovementIntegrationTest {
    @Test
    void supportsWasdAndArrowKeysWithTheMapVisible() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapLayer layer = loadMap();
            int[][] cases = {
                    {KeyEvent.VK_W, 0, -4}, {KeyEvent.VK_UP, 0, -4},
                    {KeyEvent.VK_S, 0, 4}, {KeyEvent.VK_DOWN, 0, 4},
                    {KeyEvent.VK_A, -4, 0}, {KeyEvent.VK_LEFT, -4, 0},
                    {KeyEvent.VK_D, 4, 0}, {KeyEvent.VK_RIGHT, 4, 0}
            };
            for (int[] movement : cases) {
                Player player = new Player(456, 296, 48, 4);
                GameViewModel model = new GameViewModel(new GameState(456, 296, 48,
                        PlayerAnimation.IDLE, false, 0, 10, 10));
                GameController controller = new GameController(new UpdateGameInteractor(
                        player, levelOneArena(), 960, 640, new GamePresenter(model)));
                EnemyWaveViewModel enemies = new EnemyWaveViewModel();
                final EnemyWaveController enemyController = enemyController(player, enemies);
                GamePanel panel = new GamePanel(model, PlayerSprite.wizard(), layer,
                        new EnemyWaveLayer(enemies, Map.of("slime", new SlimeSprite()),
                                new EnemyHealthBar(), new ArrowSprite()),
                        emptyProjectiles(), new PlayerHealthHud(), new HealEffectSprite(),
                        960, 640);
                KeyboardInput keyboard = new KeyboardInput();

                keyboard.keyPressed(key(panel, KeyEvent.KEY_PRESSED, movement[0]));
                tick(controller, keyboard);
                tick(enemyController, keyboard);
                keyboard.keyReleased(key(panel, KeyEvent.KEY_RELEASED, movement[0]));
                tick(controller, keyboard);
                tick(enemyController, keyboard);

                int expectedX = 456 + movement[1];
                int expectedY = 296 + movement[2];
                assertEquals(expectedX, model.getState().getPlayerX());
                assertEquals(expectedY, model.getState().getPlayerY());
                assertEquals("Wave 1", enemies.getState().getWaveLabel());
                assertEquals(3, enemies.getState().getEnemies().size());
                BufferedImage image = paint(panel);
                assertWizardDrawn(image, model.getState());
                assertEquals(Color.BLUE.getRGB(), image.getRGB(24 * 32, 5 * 32));
                assertEquals(Color.GREEN.getRGB(), image.getRGB(0, 0));
            }
        });
    }

    @Test
    void stopsTheWizardAtTheWaterEdge() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Water starts at column 22 (x = 704) on rows 4 and 5 of level1.txt.
            MapLayer layer = loadMap();
            Player player = new Player(650, 128, 48, 4);
            GameViewModel model = new GameViewModel(new GameState(650, 128, 48,
                    PlayerAnimation.IDLE, false, 0, 10, 10));
            GameController controller = new GameController(new UpdateGameInteractor(
                    player, levelOneArena(), 960, 640, new GamePresenter(model)));
            GamePanel panel = new GamePanel(model, PlayerSprite.wizard(), layer,
                    new EnemyWaveLayer(new EnemyWaveViewModel(), Map.of("slime", new SlimeSprite()),
                            new EnemyHealthBar(), new ArrowSprite()),
                    emptyProjectiles(), new PlayerHealthHud(), new HealEffectSprite(), 960, 640);
            KeyboardInput keyboard = new KeyboardInput();

            keyboard.keyPressed(key(panel, KeyEvent.KEY_PRESSED, KeyEvent.VK_D));
            for (int step = 0; step < 5; step++) {
                tick(controller, keyboard);
            }
            keyboard.keyReleased(key(panel, KeyEvent.KEY_RELEASED, KeyEvent.VK_D));

            assertEquals(704 - 48, model.getState().getPlayerX());
            assertEquals(704 - 48, player.getX(), 1e-9);
            BufferedImage image = paint(panel);
            assertWizardDrawn(image, model.getState());
            assertEquals(Color.BLUE.getRGB(), image.getRGB(832, 128));
        });
    }

    @Test
    void castsAndDrawsFireballsAcrossWaterThroughTheGameLoop() throws Exception {
        Player player = new Player(648, 136, 48, 4);
        EnemyWave wave = new EnemyWave();
        GameViewModel game = new GameViewModel(new GameState(648, 136, 48,
                PlayerAnimation.IDLE, false, 0, 10, 10));
        GameController movement = new GameController(new UpdateGameInteractor(
                player, levelOneArena(), 960, 640, new GamePresenter(game)));
        EnemyWaveViewModel enemies = new EnemyWaveViewModel();
        EnemyWaveController waves = enemyController(player, wave, enemies);
        CastSpellViewModel spells = new CastSpellViewModel();
        CastSpellPresenter presenter = new CastSpellPresenter(spells);
        InMemoryCastSpellDataAccessObject data =
                new InMemoryCastSpellDataAccessObject(player, wave);
        FireballSpell fireball = new FireballSpell();
        CastSpellController casting = new CastSpellController(
                new CastSpellInteractor(data, presenter, Map.of(fireball.getId(), fireball),
                        8, 24, 16),
                new UpdateProjectilesInteractor(data, presenter, 960, 640,
                        Map.of("fireball", new TerminalImpactBehavior())));
        GamePanel[] panel = new GamePanel[1];
        BufferedImage[] before = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new GamePanel(game, PlayerSprite.wizard(), loadMap(),
                    new EnemyWaveLayer(enemies, Map.of("slime", new SlimeSprite()),
                            new EnemyHealthBar(), new ArrowSprite()),
                    new ProjectileLayer(spells, Map.of(fireball.getId(), new FireballSprite())),
                    new PlayerHealthHud(), new HealEffectSprite(), 960, 640);
            panel[0].addMouseListener(new MouseCastInput(casting, fireball.getId()));
            before[0] = paint(panel[0]);
            panel[0].dispatchEvent(new MouseEvent(panel[0], MouseEvent.MOUSE_PRESSED,
                    0, 0, 850, 160, 1, false, MouseEvent.BUTTON1));
        });
        GameLoop loop = new GameLoop(movement, waves, casting, new KeyboardInput(), panel[0]);
        for (int tick = 0; tick < 8; tick++) {
            loop.tick();
        }

        assertEquals(1, spells.getState().getProjectiles().size());
        ProjectileDisplayData projectile = spells.getState().getProjectiles().get(0);
        assertEquals(736, projectile.getCenterX());
        assertEquals(160, projectile.getCenterY());
        assertEquals(Color.BLUE.getRGB(), before[0].getRGB(736, 160));
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage after = paint(panel[0]);
            int changed = 0;
            for (int y = 145; y < 175; y++) {
                for (int x = 720; x < 752; x++) {
                    if (before[0].getRGB(x, y) != after.getRGB(x, y)) {
                        changed++;
                    }
                }
            }
            assertTrue(changed > 0, "The moving fireball should be visible over the water.");
        });
    }

    @Test
    void movementUsesDungeonCoordinatesAtSpawnAndAtTheFarBoundary() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("dungeon1.txt");
        Player player = Main.createSession("dungeon1.txt", dungeon).getPlayer();
        GameViewModel model = playerViewModel(player);
        GameController movement = Main.createMovementController(player, dungeon, model);
        movement.tick(false, false, false, true);
        assertEquals(1892, model.getState().getPlayerX());
        assertEquals(1472, model.getState().getPlayerY());

        Player atEdge = new Player(dungeon.getWidthInPixels() - player.getSize(),
                dungeon.getHeightInPixels() - player.getSize(), player.getSize(), 4);
        GameController edgeMovement = Main.createMovementController(atEdge, dungeon, model);
        edgeMovement.tick(false, true, false, true);
        assertEquals(3984, model.getState().getPlayerX());
        assertEquals(2640, model.getState().getPlayerY());
    }

    @Test
    void walksTheWizardThroughDungeonClutterButNotIntoWalls() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("dungeon1.txt");
        // Rows 14 and 15 are open floor at columns 57 and 67, with vases, a table and crates
        // in columns 60 to 66 between them. Row 13 above column 57 is the room's north wall.
        Player player = new Player(57 * 32, 14 * 32, 48, 4);
        GameController movement = Main.createMovementController(player, dungeon,
                playerViewModel(player));

        movement.tick(true, false, false, false);
        assertEquals(14 * 32, player.getY(), 0);

        for (int tick = 0; tick < (67 - 57) * 32 / 4; tick++) {
            movement.tick(false, false, false, true);
        }
        assertEquals(67 * 32, player.getX(), 0);
        assertEquals(14 * 32, player.getY(), 0);
    }

    @Test
    void stopsTheWizardAtTheDungeonWallsInEveryDirection() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("dungeon1.txt");
        // Crossing the whole 4032 px wide map takes 1008 ticks at 4 px a tick, so every walk
        // below reaches a wall long before it ends.
        int walkTicks = dungeon.getWidthInPixels() / 4 + 1;
        int[][] directions = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] direction : directions) {
            InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt",
                    dungeon);
            Player player = session.getPlayer();
            GameController movement = Main.createMovementController(player, dungeon,
                    playerViewModel(player));
            boolean up = direction[1] < 0;
            boolean down = direction[1] > 0;
            boolean left = direction[0] < 0;
            boolean right = direction[0] > 0;
            for (int tick = 0; tick < walkTicks; tick++) {
                movement.tick(up, down, left, right);
                assertTrue(session.isWalkable(player.getFeetHitbox()),
                        "The wizard's feet walked onto a wall or water at " + player.getX()
                                + ", " + player.getY());
            }
            Hitbox stopped = player.getFeetHitbox();
            movement.tick(up, down, left, right);
            assertEquals(stopped.getX(), player.getFeetHitbox().getX(), 0);
            assertEquals(stopped.getY(), player.getFeetHitbox().getY(), 0);
            // Stopped flush against the wall: the feet's leading edge sits on a tile border.
            double leadingEdge = stopped.getY();
            if (down) {
                leadingEdge = stopped.getBottom();
            }
            if (left) {
                leadingEdge = stopped.getX();
            }
            if (right) {
                leadingEdge = stopped.getRight();
            }
            assertEquals(0, leadingEdge % 32, 0);
            if (up) {
                assertFalse(session.isWalkable(player.getHitbox()),
                        "Only the feet stop, so the body overlaps the wall above");
            }
        }
    }

    @Test
    void dungeonViewCentresTheWizardAndShowsPaddingBeyondTheOriginalCorner() throws Exception {
        FileMapDataAccessObject maps = new FileMapDataAccessObject(MapBuilder.standardTileTypes(),
                32);
        TileMap dungeon = maps.load("dungeon1.txt");
        Player player = Main.createSession("dungeon1.txt", dungeon).getPlayer();
        GameViewModel model = playerViewModel(player);
        SwingUtilities.invokeAndWait(() -> {
            MapLayer map = new MapBuilder().build(maps, "dungeon1.txt", 32, error -> fail(error));
            EnemyWaveLayer mobs = new EnemyWaveLayer(new EnemyWaveViewModel(), Map.of(),
                    new EnemyHealthBar(), new ArrowSprite());
            GamePanel panel = new GamePanel(model, PlayerSprite.wizard(), map, mobs,
                    emptyProjectiles(), new PlayerHealthHud(), new HealEffectSprite(), 960, 640);
            panel.followPlayer();
            BufferedImage start = paint(panel);
            CameraViewport camera = panel.getDisplayedViewport();
            assertEquals(480, camera.toScreenX(player.getX() + player.getSize() / 2.0));
            assertEquals(320, camera.toScreenY(player.getY() + player.getSize() / 2.0));
            assertNotEquals(Color.BLACK.getRGB(), start.getRGB(700, 480));

            model.setState(new GameState(3504, 2320, player.getSize(), PlayerAnimation.IDLE,
                    false, 0, player.getHealth(), player.getMaxHealth()));
            BufferedImage corner = paint(panel);
            assertNotEquals(Color.BLACK.getRGB(), corner.getRGB(700, 480));
            assertEquals(480, panel.getDisplayedViewport().toScreenX(3528));
            assertEquals(320, panel.getDisplayedViewport().toScreenY(2344));
        });
    }

    @Test
    void fireballFliesPastTheDungeonViewportUntilItLeavesTheWorld() throws Exception {
        TileMap dungeon = new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                .load("dungeon1.txt");
        InMemoryEnemyWaveDataAccessObject session = Main.createSession("dungeon1.txt", dungeon);
        CameraViewport camera = new CameraViewport(playerViewModel(session.getPlayer()).getState(),
                960, 640);
        FireballSpell fireball = new FireballSpell();
        CastSpellViewModel spells = new CastSpellViewModel();
        CastSpellController casting = Main.createCastController(session.getPlayer(),
                session.getEnemyWave(), dungeon, spells,
                Main.createProjectileConfiguration(fireball, new CrystalBurstSpell()));

        casting.queueScreenCast(fireball.getId(), camera, camera.getWidth() - 1,
                camera.getHeight() / 2);
        casting.tick();
        assertEquals(1, spells.getState().getProjectiles().size());
        double lastRight = 0;
        for (int tick = 0; tick < dungeon.getWidthInPixels(); tick++) {
            if (spells.getState().getProjectiles().isEmpty()) {
                break;
            }
            ProjectileDisplayData shot = spells.getState().getProjectiles().get(0);
            lastRight = shot.getCenterX() + shot.getWidth() / 2;
            assertTrue(lastRight <= dungeon.getWidthInPixels());
            casting.tick();
        }
        assertTrue(lastRight > camera.toWorldX(camera.getWidth()));
        assertEquals(dungeon.getWidthInPixels(), lastRight, 8);
        assertTrue(spells.getState().getProjectiles().isEmpty());
    }

    private static GameViewModel playerViewModel(Player player) {
        return new GameViewModel(new GameState((int) player.getX(), (int) player.getY(),
                player.getSize(), PlayerAnimation.IDLE, false, 0,
                player.getHealth(), player.getMaxHealth()));
    }

    private static ProjectileLayer emptyProjectiles() {
        return new ProjectileLayer(new CastSpellViewModel(), Map.of());
    }

    private static void assertWizardDrawn(BufferedImage image, GameState state) {
        BufferedImage expected = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = expected.createGraphics();
        try {
            PlayerSprite.wizard().draw(graphics, state);
        } finally {
            graphics.dispose();
        }
        int opaquePixels = 0;
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                if ((expected.getRGB(x, y) >>> 24) == 255) {
                    assertEquals(expected.getRGB(x, y), image.getRGB(x, y));
                    opaquePixels++;
                }
            }
        }
        assertTrue(opaquePixels > 0, "The wizard should be drawn above the terrain.");
    }

    private static MapLayer loadMap() {
        return new MapBuilder().build("level1.txt", 32,
                Map.of(0, "/tiles/water.png", 1, "/tiles/dirt.png"), message -> fail(message));
    }

    /** Gives the movement use case the same level1.txt terrain that {@link #loadMap} draws. */
    private static InMemoryUpdateGameDataAccessObject levelOneArena() {
        try {
            return new InMemoryUpdateGameDataAccessObject(
                    new FileMapDataAccessObject(MapBuilder.standardTileTypes(), 32)
                            .load("level1.txt"));
        } catch (MapLoadingException error) {
            return fail(error.getMessage());
        }
    }

    private static KeyEvent key(GamePanel panel, int eventId, int keyCode) {
        return new KeyEvent(panel, eventId, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED);
    }

    private static EnemyWaveController enemyController(Player player, EnemyWaveViewModel model) {
        return enemyController(player, new EnemyWave(), model);
    }

    private static EnemyWaveController enemyController(Player player, EnemyWave wave,
                                                       EnemyWaveViewModel model) {
        return new EnemyWaveController(new GenerateMobWavesInteractor(
                new InMemoryEnemyWaveDataAccessObject(player, wave),
                new EnemyWavePresenter(model), new EdgeSpawnPositionStrategy(16),
                new MobWaveSettings(3, 56, 34, 2), 960, 640));
    }

    private static void tick(GameController controller, KeyboardInput keyboard) {
        controller.tick(keyboard.isUp(), keyboard.isDown(), keyboard.isLeft(), keyboard.isRight());
    }

    private static void tick(EnemyWaveController controller, KeyboardInput keyboard) {
        controller.tick(keyboard.isUp(), keyboard.isDown(), keyboard.isLeft(), keyboard.isRight());
    }

    private static BufferedImage paint(GamePanel panel) {
        panel.setSize(panel.getPreferredSize());
        BufferedImage image = new BufferedImage(
                panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
