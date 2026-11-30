package app;

import data_access.CachingMapDataAccessObject;
import data_access.FileMapDataAccessObject;
import data_access.InMemoryCastSpellDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.CrystalBurstSpell;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import entity.ProjectileDefinition;
import entity.ShardFan;
import entity.Spell;
import entity.TileMap;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.cast_spell.CastSpellPresenter;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.enemy_wave.EnemyWavePresenter;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GameController;
import interface_adapter.game.GamePresenter;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import interface_adapter.main_menu.MainMenuController;
import interface_adapter.main_menu.QuitGamePresenter;
import interface_adapter.main_menu.StartRunPresenter;
import interface_adapter.pause.PauseGamePresenter;
import interface_adapter.pause.PauseMenuController;
import interface_adapter.pause.ResumeGamePresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.ProjectileImpactBehavior;
import use_case.cast_spell.ShatterIntoFanBehavior;
import use_case.cast_spell.TerminalImpactBehavior;
import use_case.cast_spell.UpdateProjectilesInteractor;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import use_case.load_map.MapDataAccessInterface;
import use_case.load_map.MapLoadingException;
import use_case.pause_game.PauseGameInteractor;
import use_case.prepare_spell.CapturedDrawing;
import use_case.quit_game.QuitGameInteractor;
import use_case.resume_game.ResumeGameInteractor;
import use_case.start_run.StartRunInteractor;
import use_case.update_game.UpdateGameInteractor;
import view.CrystalCastInput;
import view.CrystalSprite;
import view.EnemyWaveLayer;
import view.FireballSprite;
import view.GamePanel;
import view.GameWindow;
import view.HitboxOverlayKey;
import view.KeyboardInput;
import view.MainMenuPanel;
import view.MapLayer;
import view.MouseCastInput;
import view.PauseKey;
import view.PausePanel;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.ProjectileSprite;
import view.ScreenDeck;
import view.SlimeSprite;

/** Assembles the game, prepares its map, and starts it on Swing's event thread. */
public class Main {
    private static final int SCREEN_WIDTH = 960;
    private static final int SCREEN_HEIGHT = 640;
    private static final int PLAYER_SIZE = 48;
    private static final double PLAYER_SPEED = 4;
    private static final int TILE_SIZE = 32;
    private static final String STARTING_MAP = "level1.txt";
    // The main menu shows the same wizard twice as large as in the arena.
    private static final int MENU_WIZARD_SCALE = 6;

    // Mob waves (tunable MVP defaults). The 56 x 34 hitbox matches the slime art at exactly
    // 2x scale, which keeps the pixel art crisp. Speed is half the player's, so they can outrun it.
    private static final int ENEMIES_PER_WAVE = 3;
    // Each wave has one more slime than the last (3, 4, 5, ...), so rounds get harder.
    private static final int EXTRA_ENEMIES_PER_WAVE = 1;
    // ... until the cap: every wave from wave 8 on has 10 slimes.
    private static final int MAX_ENEMIES_PER_WAVE = 10;
    private static final double ENEMY_WIDTH = 56;
    private static final double ENEMY_HEIGHT = 34;
    private static final double ENEMY_SPEED = 2;
    private static final double SPAWN_EDGE_MARGIN = 16;
    // Random spawns land 16 to 80 px in from an edge, at least 192 px (6 tiles) from the player.
    private static final double SPAWN_BAND_DEPTH = 64;
    private static final double SPAWN_MIN_PLAYER_DISTANCE = 192;
    private static final int SPAWN_CANDIDATES = 200;
    // Living slimes keep at least this many pixels between each other so they never stack.
    private static final double ENEMY_SPACING = 2;

    // Fireball settings (tunable MVP defaults).
    private static final double PROJECTILE_SPEED = 8;
    private static final double PROJECTILE_WIDTH = 24;
    private static final double PROJECTILE_HEIGHT = 16;
    private static final double CRYSTAL_CORE_SPEED = 8;
    private static final double CRYSTAL_CORE_SIZE = 16;
    private static final double CRYSTAL_SHARD_SPEED = 10;
    private static final double CRYSTAL_SHARD_SIZE = 8;
    private static final List<Double> SHARD_FAN_DEGREES = List.of(-25.0, 0.0, 25.0);
    private static final String FIREBALL_TYPE = "fireball";
    private static final String CRYSTAL_CORE_TYPE = "crystal_core";
    private static final String CRYSTAL_SHARD_TYPE = "crystal_shard";

    /**
     * Starts the game.
     *
     * @param args ignored
     */
    public static void main(String[] args) {
        // Build the window on Swing's thread (Swing should only be used from that thread).
        SwingUtilities.invokeLater(() -> start());
    }

    private static void start() {
        // Load and prepare the map before opening the window or starting the loop. The map file
        // is read once: drawing loads it first, and the enemies get the same remembered map.
        MapDataAccessInterface maps = new CachingMapDataAccessObject(
                new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
        MapLayer mapLayer = new MapBuilder().build(maps, STARTING_MAP, TILE_SIZE,
                Map.of(0, "/tiles/water.png", 1, "/tiles/dirt.png"),
                message -> GameWindow.showStartupError(message));
        if (mapLayer == null) {
            return;
        }
        TileMap enemyTerrain = loadEnemyTerrain(maps);
        if (enemyTerrain == null) {
            return;
        }

        // Entities
        Player player = new Player((SCREEN_WIDTH - PLAYER_SIZE) / 2.0,
                (SCREEN_HEIGHT - PLAYER_SIZE) / 2.0, PLAYER_SIZE, PLAYER_SPEED);
        EnemyWave enemyWave = new EnemyWave();

        // Interface adapters + use case
        GameViewModel viewModel = new GameViewModel(
                new GameState((int) player.getX(), (int) player.getY(), player.getSize(),
                        PlayerAnimation.IDLE, player.isFacingLeft(), 0));
        GamePresenter presenter = new GamePresenter(viewModel);
        UpdateGameInteractor updateGame = new UpdateGameInteractor(player, SCREEN_WIDTH,
                SCREEN_HEIGHT, presenter);
        final GameController controller = new GameController(updateGame);

        // Generate Mob Waves: shares the same player object, so enemies chase where it really is.
        // A defeated slime stays exactly as long as its death animation takes to play once.
        SlimeSprite slimeSprite = new SlimeSprite();
        EnemyWaveViewModel enemyWaveViewModel = new EnemyWaveViewModel();
        GenerateMobWavesInteractor generateMobWaves = new GenerateMobWavesInteractor(
                new InMemoryEnemyWaveDataAccessObject(player, enemyWave, enemyTerrain),
                new EnemyWavePresenter(enemyWaveViewModel),
                new RandomEdgeSpawnPositionStrategy(new Random(), SPAWN_EDGE_MARGIN,
                        SPAWN_BAND_DEPTH, SPAWN_MIN_PLAYER_DISTANCE, SPAWN_CANDIDATES),
                new MobWaveSettings(ENEMIES_PER_WAVE, ENEMY_WIDTH, ENEMY_HEIGHT, ENEMY_SPEED,
                        ENEMY_SPACING, slimeSprite.getDeathAnimationTicks(),
                        EXTRA_ENEMIES_PER_WAVE, MAX_ENEMIES_PER_WAVE),
                SCREEN_WIDTH, SCREEN_HEIGHT);
        final EnemyWaveController enemyWaveController = new EnemyWaveController(generateMobWaves);

        // Cast a Spell: shares the same player and enemy wave.
        CastSpellViewModel castSpellViewModel = new CastSpellViewModel();
        CastSpellPresenter castSpellPresenter = new CastSpellPresenter(castSpellViewModel);
        InMemoryCastSpellDataAccessObject castDataAccess =
                new InMemoryCastSpellDataAccessObject(player, enemyWave);
        FireballSpell fireball = new FireballSpell();
        CrystalBurstSpell crystal = new CrystalBurstSpell();
        ProjectileConfiguration projectiles;
        try {
            projectiles = createProjectileConfiguration(fireball, crystal);
        } catch (IllegalArgumentException | IllegalStateException error) {
            GameWindow.showStartupError("Unable to configure projectiles: " + error.getMessage());
            return;
        }
        final CastSpellController castSpellController = new CastSpellController(
                new CastSpellInteractor(castDataAccess, castSpellPresenter,
                        projectiles.getCastDefinitions()),
                new UpdateProjectilesInteractor(castDataAccess, castSpellPresenter,
                        SCREEN_WIDTH, SCREEN_HEIGHT, projectiles.getImpactBehaviors()));

        // Frameworks: Swing window, input, loop
        KeyboardInput keyboard = new KeyboardInput();
        EnemyWaveLayer enemyWaveLayer = new EnemyWaveLayer(enemyWaveViewModel, slimeSprite);
        ProjectileLayer projectileLayer = new ProjectileLayer(castSpellViewModel,
                projectiles.getSprites());
        GamePanel panel = new GamePanel(viewModel, PlayerSprite.wizard(), mapLayer, enemyWaveLayer,
                projectileLayer, SCREEN_WIDTH, SCREEN_HEIGHT);
        panel.addKeyListener(keyboard);
        panel.addFocusListener(keyboard.focus());
        panel.addKeyListener(new HitboxOverlayKey(enemyWaveLayer));

        // Screens: the window opens on the main menu.
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        ScreenDeck deck = buildScreens(screens, panel);
        GameWindow window = new GameWindow(deck);
        // Retain the latest complete handoff in memory for development and future integration.
        AtomicReference<CapturedDrawing> latestDrawing = new AtomicReference<>();
        DrawingFeature.installForCurrentMode(panel,
                new MouseCastInput(castSpellController, fireball.getId()),
                capture -> latestDrawing.set(capture))
                .ifPresentOrElse(drawing -> drawing.watchWindow(window), () -> {
                    CrystalCastInput crystalInput = new CrystalCastInput(
                            castSpellController, panel, crystal.getId());
                    panel.addKeyListener(crystalInput);
                    panel.addFocusListener(crystalInput);
                });
        window.setVisible(true);
        deck.showActiveScreen();

        GameLoop loop = new GameLoop(controller, enemyWaveController, castSpellController,
                keyboard, panel);
        runLoopOnlyInArena(screens, loop);
    }

    /**
     * Builds the main menu, the arena and the pause menu, and the use cases that move between
     * them: Play shows the arena, Escape in the arena pauses, Resume returns to it, and Exit or
     * Quit closes the game.
     *
     * @param screens the shared active-screen state
     * @param arena   the game panel, shown as the GAME screen
     * @return the deck holding every screen, following {@code screens}
     */
    private static ScreenDeck buildScreens(ScreenViewModel screens, GamePanel arena) {
        QuitGameInteractor quitGame = new QuitGameInteractor(new QuitGamePresenter(screens));
        MainMenuController menuController = new MainMenuController(
                new StartRunInteractor(new StartRunPresenter(screens)), quitGame);
        PauseMenuController pauseController = new PauseMenuController(
                new PauseGameInteractor(new PauseGamePresenter(screens)),
                new ResumeGameInteractor(new ResumeGamePresenter(screens)), quitGame);
        PauseKey.bind(arena, pauseController);

        ScreenDeck deck = new ScreenDeck(screens);
        deck.addScreen(Screen.MAIN_MENU, new MainMenuPanel(menuController,
                PlayerSprite.wizard(MENU_WIZARD_SCALE), SCREEN_WIDTH, SCREEN_HEIGHT));
        deck.addScreen(Screen.GAME, arena);
        deck.addOverlay(Screen.PAUSED, Screen.GAME, new PausePanel(pauseController));
        return deck;
    }

    /**
     * Runs the game loop only while the arena is the active screen: it starts the first time the
     * arena shows, pauses behind any other screen (such as the pause menu), and resumes when the
     * arena comes back.
     *
     * @param screens the active-screen state to follow
     * @param loop    the loop to start, pause and resume
     */
    private static void runLoopOnlyInArena(ScreenViewModel screens, GameLoop loop) {
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN, event -> {
            if (screens.getActiveScreen() == Screen.GAME) {
                loop.resume();
                loop.start();
            } else {
                loop.pause();
            }
        });
    }

    /**
     * Builds and validates the projectile configuration used by the running game.
     *
     * @param fireball identity used by the existing left-click control
     * @param crystal identity used by the E-key control
     * @return complete immutable registries, including non-castable shard definitions
     * @throws NullPointerException if either spell is null
     * @throws IllegalArgumentException if definitions or cast registrations are inconsistent
     * @throws IllegalStateException if an impact behavior or usable sprite is missing
     */
    static ProjectileConfiguration createProjectileConfiguration(Spell fireball, Spell crystal) {
        ProjectileDefinition fireballFlight = new ProjectileDefinition(fireball, FIREBALL_TYPE,
                PROJECTILE_SPEED, PROJECTILE_WIDTH, PROJECTILE_HEIGHT);
        ProjectileDefinition crystalFlight = new ProjectileDefinition(crystal, CRYSTAL_CORE_TYPE,
                CRYSTAL_CORE_SPEED, CRYSTAL_CORE_SIZE, CRYSTAL_CORE_SIZE);
        ProjectileDefinition shardFlight = new ProjectileDefinition(crystal, CRYSTAL_SHARD_TYPE,
                CRYSTAL_SHARD_SPEED, CRYSTAL_SHARD_SIZE, CRYSTAL_SHARD_SIZE);
        TerminalImpactBehavior terminal = new TerminalImpactBehavior();
        ShatterIntoFanBehavior shatter = new ShatterIntoFanBehavior(
                new ShardFan(shardFlight, SHARD_FAN_DEGREES));
        Map<String, ProjectileImpactBehavior> behaviors = Map.of(
                fireballFlight.getProjectileTypeId(), terminal,
                crystalFlight.getProjectileTypeId(), shatter,
                shardFlight.getProjectileTypeId(), terminal);
        Map<String, ProjectileSprite> sprites = Map.of(
                fireballFlight.getProjectileTypeId(), new FireballSprite(),
                crystalFlight.getProjectileTypeId(), new CrystalSprite(
                        "/sprites/spells/crystal_burst/crystal-core-flight.png",
                        "/sprites/spells/crystal_burst/crystal-core-shatter.png"),
                shardFlight.getProjectileTypeId(), new CrystalSprite(
                        "/sprites/spells/crystal_burst/crystal-shard-flight.png",
                        "/sprites/spells/crystal_burst/crystal-shard-impact.png"));
        return new ProjectileConfiguration(List.of(fireballFlight, crystalFlight, shardFlight),
                Map.of(fireball.getId(), fireballFlight, crystal.getId(), crystalFlight),
                behaviors, sprites);
    }

    /**
     * Gets the starting map's terrain for the enemies' walkability checks. MapBuilder has already
     * loaded it through the same caching source, so this returns that map without reading the
     * file again.
     *
     * @param maps the shared map source that MapBuilder used
     * @return the terrain, or {@code null} after reporting an error
     */
    private static TileMap loadEnemyTerrain(MapDataAccessInterface maps) {
        try {
            return maps.load(STARTING_MAP);
        } catch (MapLoadingException error) {
            GameWindow.showStartupError(error.getMessage());
            return null;
        }
    }
}
