package app;

import data_access.CachingMapDataAccessObject;
import data_access.FileMapDataAccessObject;
import data_access.InMemoryCastSpellDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import entity.CrystalBurstSpell;
import entity.Enemy;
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
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.SwingUtilities;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.ProjectileImpactBehavior;
import use_case.cast_spell.ShatterIntoFanBehavior;
import use_case.cast_spell.TerminalImpactBehavior;
import use_case.cast_spell.UpdateProjectilesInteractor;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.MobCombatSettings;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import use_case.load_map.MapDataAccessInterface;
import use_case.load_map.MapLoadingException;
import use_case.update_game.UpdateGameInteractor;
import view.ArrowSprite;
import view.CrystalCastInput;
import view.CrystalSprite;
import view.EnemyHealthBar;
import view.EnemyWaveLayer;
import view.FireballSprite;
import view.GamePanel;
import view.GameWindow;
import view.HitboxOverlayKey;
import view.KeyboardInput;
import view.MapLayer;
import view.MouseCastInput;
import view.PlayerHealthHud;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.ProjectileSprite;
import view.SlimeSprite;

/** Assembles the game, prepares its map, and starts it on Swing's event thread. */
public class Main {
    private static final int SCREEN_WIDTH = 960;
    private static final int SCREEN_HEIGHT = 640;
    private static final int PLAYER_SIZE = 48;
    private static final double PLAYER_SPEED = 4;
    private static final int TILE_SIZE = 32;
    private static final String STARTING_MAP = "level1.txt";
    // The player starts with 10 health; each slime hit takes 1.
    private static final int PLAYER_MAX_HEALTH = 10;

    // Mob waves (tunable MVP defaults). The 56 x 34 hitbox matches the slime art at exactly
    // 2x scale, which keeps the pixel art crisp. Speed is 1.8 px per tick (10% under half the
    // player's 4), so the player can outrun them.
    private static final int ENEMIES_PER_WAVE = 3;
    // Each wave has one more slime than the last (3, 4, 5, ...), so rounds get harder.
    private static final int EXTRA_ENEMIES_PER_WAVE = 1;
    // ... until the cap: every wave from wave 8 on has 10 slimes.
    private static final int MAX_ENEMIES_PER_WAVE = 10;
    private static final double ENEMY_WIDTH = 56;
    private static final double ENEMY_HEIGHT = 34;
    private static final double ENEMY_SPEED = 1.8;
    private static final double SPAWN_EDGE_MARGIN = 16;
    // Random spawns land 16 to 80 px in from an edge, at least 192 px (6 tiles) from the player.
    private static final double SPAWN_BAND_DEPTH = 64;
    private static final double SPAWN_MIN_PLAYER_DISTANCE = 192;
    private static final int SPAWN_CANDIDATES = 200;
    // Living slimes keep at least this many pixels between each other so they never stack.
    private static final double ENEMY_SPACING = 2;
    // Combat: a slime has 1 health, and a touching slime deals 1 damage at most once a second.
    private static final int ENEMY_HEALTH = 1;
    private static final int ENEMY_CONTACT_DAMAGE = 1;
    private static final int ENEMY_ATTACK_COOLDOWN_TICKS = 60;
    // A hit knocks the player one tile (32 px) away from the slime over 12 ticks (0.2 s), during
    // which the player cannot steer and plays the hurt animation once.
    private static final double KNOCKBACK_DISTANCE = 32;
    private static final int KNOCKBACK_TICKS = 12;

    // Fireball settings (tunable MVP defaults).
    private static final double PROJECTILE_SPEED = 8;
    private static final double PROJECTILE_WIDTH = 24;
    private static final double PROJECTILE_HEIGHT = 16;
    private static final double CRYSTAL_CORE_SPEED = 8;
    private static final double CRYSTAL_CORE_SIZE = 16;
    private static final double CRYSTAL_SHARD_SPEED = 10;
    private static final double CRYSTAL_SHARD_SIZE = 8;
    private static final List<Double> SHARD_FAN_DEGREES = List.of(-25.0, 0.0, 25.0);
    // Spell damage. A fireball also hurts every slime in a 3 x 3 tile square around its impact;
    // the crystal core hits hard, and each of its shards hits like a fireball without the blast.
    private static final int FIREBALL_DAMAGE = 1;
    private static final double FIREBALL_BLAST_SIZE = 3 * TILE_SIZE;
    private static final int CRYSTAL_CORE_DAMAGE = 3;
    private static final int CRYSTAL_SHARD_DAMAGE = 1;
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
                (SCREEN_HEIGHT - PLAYER_SIZE) / 2.0, PLAYER_SIZE, PLAYER_SPEED,
                PLAYER_MAX_HEALTH);
        EnemyWave enemyWave = new EnemyWave();

        // Interface adapters + use case
        GameViewModel viewModel = new GameViewModel(
                new GameState((int) player.getX(), (int) player.getY(), player.getSize(),
                        PlayerAnimation.IDLE, player.isFacingLeft(), 0, player.getHealth(),
                        player.getMaxHealth()));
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
                new MobCombatSettings(ENEMY_HEALTH, ENEMY_CONTACT_DAMAGE,
                        ENEMY_ATTACK_COOLDOWN_TICKS, KNOCKBACK_DISTANCE, KNOCKBACK_TICKS),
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
        CastSpellController castSpellController = new CastSpellController(
                new CastSpellInteractor(castDataAccess, castSpellPresenter,
                        projectiles.getCastDefinitions()),
                new UpdateProjectilesInteractor(castDataAccess, castSpellPresenter,
                        SCREEN_WIDTH, SCREEN_HEIGHT, projectiles.getImpactBehaviors()));

        // Frameworks: Swing window, input, loop
        KeyboardInput keyboard = new KeyboardInput();
        EnemyWaveLayer enemyWaveLayer = new EnemyWaveLayer(enemyWaveViewModel,
                Map.of(Enemy.DEFAULT_TYPE_ID, slimeSprite), new EnemyHealthBar(),
                new ArrowSprite());
        ProjectileLayer projectileLayer = new ProjectileLayer(castSpellViewModel,
                projectiles.getSprites());
        GamePanel panel = new GamePanel(viewModel, PlayerSprite.wizard(), mapLayer, enemyWaveLayer,
                projectileLayer, new PlayerHealthHud(), SCREEN_WIDTH, SCREEN_HEIGHT);
        panel.addKeyListener(keyboard);
        panel.addKeyListener(new HitboxOverlayKey(enemyWaveLayer));
        GameWindow window = new GameWindow(panel);
        DrawingFeature.installRecognition(panel,
                        new MouseCastInput(castSpellController, fireball.getId()),
                        projectiles.getCastDefinitions().keySet(), castSpellController::queueCast)
                .ifPresentOrElse(drawing -> drawing.watchWindow(window), () -> {
                    CrystalCastInput crystalInput = new CrystalCastInput(
                            castSpellController, panel, crystal.getId());
                    panel.addKeyListener(crystalInput);
                    panel.addFocusListener(crystalInput);
                });
        window.setVisible(true);
        panel.requestFocusInWindow();

        new GameLoop(controller, enemyWaveController, castSpellController, keyboard, panel).start();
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
                PROJECTILE_SPEED, PROJECTILE_WIDTH, PROJECTILE_HEIGHT, FIREBALL_DAMAGE,
                FIREBALL_BLAST_SIZE);
        ProjectileDefinition crystalFlight = new ProjectileDefinition(crystal, CRYSTAL_CORE_TYPE,
                CRYSTAL_CORE_SPEED, CRYSTAL_CORE_SIZE, CRYSTAL_CORE_SIZE, CRYSTAL_CORE_DAMAGE, 0);
        ProjectileDefinition shardFlight = new ProjectileDefinition(crystal, CRYSTAL_SHARD_TYPE,
                CRYSTAL_SHARD_SPEED, CRYSTAL_SHARD_SIZE, CRYSTAL_SHARD_SIZE,
                CRYSTAL_SHARD_DAMAGE, 0);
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
