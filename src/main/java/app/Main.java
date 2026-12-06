package app;

import data_access.CachingMapDataAccessObject;
import data_access.DevMiniToolsRunCardRenderer;
import data_access.FileMapDataAccessObject;
import data_access.InMemoryCastSpellDataAccessObject;
import data_access.InMemoryEnemyWaveDataAccessObject;
import data_access.InMemoryRunDataAccessObject;
import data_access.InMemoryShieldDataAccessObject;
import data_access.LocalRunCardFileWriter;
import data_access.RenderJobLimits;
import data_access.TerrainLineOfSightDataAccessObject;
import entity.ChainLightningSettings;
import entity.ChainLightningSpell;
import entity.CrystalBurstSpell;
import entity.EnemyProjectile;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Hitbox;
import entity.MeteorShowerSettings;
import entity.MeteorShowerSpell;
import entity.Player;
import entity.ProjectileDefinition;
import entity.ShardFan;
import entity.Shield;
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
import interface_adapter.game_over.EndRunController;
import interface_adapter.game_over.EndRunPresenter;
import interface_adapter.game_over.GameOverController;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.game_over.SaveRunCardPresenter;
import interface_adapter.main_menu.MainMenuController;
import interface_adapter.main_menu.QuitGamePresenter;
import interface_adapter.main_menu.StartRunPresenter;
import interface_adapter.pause.PauseGamePresenter;
import interface_adapter.pause.PauseMenuController;
import interface_adapter.pause.ResumeGamePresenter;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.shield.ShieldController;
import interface_adapter.shield.ShieldPresenter;
import interface_adapter.shield.ShieldViewModel;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import javax.swing.SwingUtilities;
import use_case.cast_spell.CastMeteorShowerInteractor;
import use_case.cast_spell.CastSpellInputBoundary;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.ChainLightningCastInteractor;
import use_case.cast_spell.ProjectileImpactBehavior;
import use_case.cast_spell.ShatterIntoFanBehavior;
import use_case.cast_spell.ShieldCastGuard;
import use_case.cast_spell.ShieldStatusDataAccessInterface;
import use_case.cast_spell.TerminalImpactBehavior;
import use_case.cast_spell.UpdateMeteorShowersInteractor;
import use_case.cast_spell.UpdateProjectilesInteractor;
import use_case.end_run.EndRunInteractor;
import use_case.generate_mob_waves.ArrowShot;
import use_case.generate_mob_waves.BossBehavior;
import use_case.generate_mob_waves.BossPace;
import use_case.generate_mob_waves.BossRanges;
import use_case.generate_mob_waves.BossWaveRoster;
import use_case.generate_mob_waves.ContactBehavior;
import use_case.generate_mob_waves.EnemyKind;
import use_case.generate_mob_waves.EnrageRule;
import use_case.generate_mob_waves.FirstAvailableSpawnPositionStrategy;
import use_case.generate_mob_waves.FlowFieldChase;
import use_case.generate_mob_waves.GenerateMobWavesInteractor;
import use_case.generate_mob_waves.GroundWave;
import use_case.generate_mob_waves.Knockback;
import use_case.generate_mob_waves.LeapMove;
import use_case.generate_mob_waves.LungeComboMove;
import use_case.generate_mob_waves.MobOdds;
import use_case.generate_mob_waves.MobWaveSettings;
import use_case.generate_mob_waves.NearPlayerSpawnPositionStrategy;
import use_case.generate_mob_waves.RandomEdgeSpawnPositionStrategy;
import use_case.generate_mob_waves.RangedBehavior;
import use_case.generate_mob_waves.ReachSwingBehavior;
import use_case.generate_mob_waves.RoarMove;
import use_case.generate_mob_waves.ScriptedWaveRoster;
import use_case.generate_mob_waves.ShovingBehavior;
import use_case.generate_mob_waves.SlamWaveMove;
import use_case.generate_mob_waves.StrikeMove;
import use_case.generate_mob_waves.StrikeZone;
import use_case.generate_mob_waves.WaveRoster;
import use_case.load_map.MapDataAccessInterface;
import use_case.load_map.MapLoadingException;
import use_case.pause_game.PauseGameInteractor;
import use_case.quit_game.QuitGameInteractor;
import use_case.raise_shield.RaiseShieldInteractor;
import use_case.resume_game.ResumeGameInteractor;
import use_case.save_run_card.SaveRunCardInteractor;
import use_case.start_run.StartRunInteractor;
import use_case.update_game.UpdateGameInteractor;
import view.ArenaSnapshot;
import view.ArrowSprite;
import view.BossHealthBar;
import view.ChainLightningCastInput;
import view.CrystalCastInput;
import view.CrystalSprite;
import view.EnemyHealthBar;
import view.EnemySprite;
import view.EnemyWaveLayer;
import view.FireballSprite;
import view.GameOverPanel;
import view.GamePanel;
import view.GameWindow;
import view.GoldSnapRenderer;
import view.HealEffectSprite;
import view.HitboxOverlayKey;
import view.KeyboardInput;
import view.MainMenuPanel;
import view.MapLayer;
import view.MeteorShowerLayer;
import view.MeteorShowerSprite;
import view.MissileSprite;
import view.MouseCastInput;
import view.PauseKey;
import view.PausePanel;
import view.PlayerHealthHud;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.ProjectileSprite;
import view.ScreenDeck;
import view.ShieldKey;
import view.ShieldLayer;
import view.ShockwaveSprite;
import view.SlimeSprite;
import view.SpellPathLayer;
import view.SwingRunCardDestinationChooser;

/** Assembles the game, prepares its map, and starts it on Swing's event thread. */
public class Main {
    private static final int SCREEN_WIDTH = 960;
    private static final int SCREEN_HEIGHT = 640;
    private static final int PLAYER_SIZE = 48;
    private static final double PLAYER_SPEED = 4;
    private static final int TILE_SIZE = 32;
    private static final String DUNGEON_MAP = "dungeon1.txt";
    private static final String STARTING_MAP = DUNGEON_MAP;
    private static final int DUNGEON_START_COLUMN = 44;
    private static final int DUNGEON_START_ROW = 36;
    // The main menu shows the same wizard twice as large as in the arena.
    private static final int MENU_WIZARD_SCALE = 6;
    // The player starts with 10 health; each slime hit takes 1.
    private static final int PLAYER_MAX_HEALTH = 10;
    // Save Run Card, rendered by DevMiniTools: 10 s to connect, 30 s for any one response, and
    // 120 s for the whole render (submit, wait for the job, download), checking the job every
    // 1.5 s at most 60 times. These are our limits, not the service's; tune them after testing.
    private static final int RUN_CARD_CONNECT_SECONDS = 10;
    private static final int RUN_CARD_REQUEST_SECONDS = 30;
    private static final int RUN_CARD_DEADLINE_SECONDS = 120;
    private static final int RUN_CARD_POLL_MILLIS = 1500;
    private static final int RUN_CARD_MAX_POLLS = 60;

    // Targeting defaults. Each enemy in the chain loses 2 health, so lightning can finish an
    // archer that one Fireball blast has already hurt.
    private static final int LIGHTNING_MAX_TARGETS = 3;
    private static final double LIGHTNING_INITIAL_REACH = 320;
    private static final double LIGHTNING_AIM_TOLERANCE = 128;
    private static final double LIGHTNING_JUMP_RANGE = 192;
    private static final int LIGHTNING_DAMAGE = 2;

    // Mob waves (tunable MVP defaults).
    private static final int ENEMIES_PER_WAVE = 3;
    // Each wave has one more mob than the last (3, 4, 5, ...), so rounds get harder.
    private static final int EXTRA_ENEMIES_PER_WAVE = 1;
    // ... until the cap: every wave from wave 8 on has 10 mobs.
    private static final int MAX_ENEMIES_PER_WAVE = 10;
    // Starting each new wave heals the player 1, never above max health.
    private static final int HEAL_PER_WAVE = 1;
    // Every wave after the first makes all mobs 3.75% faster than their base speed, up to 30%
    // faster from wave 9, so kiting them in circles gets harder as the run goes on.
    private static final double SPEED_GAIN_PER_WAVE = 0.0375;
    private static final double MAX_SPEED_GAIN = 0.30;
    // Every hitbox matches its art at exactly 2x scale, which keeps the pixel art crisp.
    // Slime: speed 1.8 px per tick (10% under half the player's 4), 1 health, and a touch deals
    // 1 damage at most once a second.
    static final String SLIME = "slime";
    private static final double SLIME_WIDTH = 56;
    private static final double SLIME_HEIGHT = 34;
    private static final double SLIME_SPEED = 1.8;
    private static final int SLIME_HEALTH = 1;
    private static final int SLIME_DAMAGE = 1;
    private static final int SLIME_COOLDOWN_TICKS = 60;
    // Armored orc (brute): slow, 5 health. From up to one tile (32 px) away it winds up a 3-damage
    // axe swing; the blow lands on the swing's big frame (tick 24 of the 42-tick animation), and
    // a new swing can start every 2 seconds.
    static final String ORC = "armored_orc";
    private static final double ORC_WIDTH = 50;
    private static final double ORC_HEIGHT = 42;
    private static final double ORC_SPEED = 1.2;
    private static final int ORC_HEALTH = 5;
    private static final int ORC_DAMAGE = 3;
    private static final double ORC_REACH = TILE_SIZE;
    static final int ORC_TICKS_PER_FRAME = 6;
    static final int ORC_STRIKE_TICKS = 24;
    static final int ORC_SWING_TICKS = 42;
    private static final int ORC_COOLDOWN_TICKS = 120;
    // Skeleton archer (ranger): medium speed, 3 health. It shoots from up to 5 tiles away, backs
    // off inside 3 tiles, and its 2-damage arrow flies on the bow's release frame (tick 36 of the
    // 54-tick animation); a new shot can start every 2.5 seconds.
    static final String ARCHER = "skeleton_archer";
    private static final double ARCHER_WIDTH = 42;
    private static final double ARCHER_HEIGHT = 46;
    private static final double ARCHER_SPEED = 1.5;
    private static final int ARCHER_HEALTH = 3;
    private static final double ARCHER_SHOOT_RANGE = 5 * TILE_SIZE;
    private static final double ARCHER_RETREAT_RANGE = 3 * TILE_SIZE;
    static final int ARCHER_TICKS_PER_FRAME = 6;
    static final int ARCHER_RELEASE_TICKS = 36;
    static final int ARCHER_SHOT_TICKS = 54;
    private static final int ARCHER_COOLDOWN_TICKS = 150;
    private static final int ARROW_DAMAGE = 2;
    private static final double ARROW_SPEED = 5;
    private static final double ARROW_SIZE = 10;
    // Werebear (boss): every 5th wave replaces one slime with it. Its art is drawn at exactly 3x
    // (the other mobs use 2x), so it is bigger than the orc yet, at 63 x 57, still fits the
    // dungeon's 2-tile (64 px) corridors. 20 health in wave 5 and 5 more each later boss wave;
    // clearing a boss wave heals 3 instead of 1. All timings are 6 ticks per animation frame.
    static final String WEREBEAR = "werebear";
    private static final double WEREBEAR_WIDTH = 63;
    private static final double WEREBEAR_HEIGHT = 57;
    private static final double WEREBEAR_SPEED = 1.3;
    private static final int WEREBEAR_HEALTH = 20;
    private static final int WEREBEAR_HEALTH_PER_RETURN = 5;
    private static final int BOSS_WAVE_INTERVAL = 5;
    private static final int BOSS_CLEAR_HEAL = 3;
    static final int WEREBEAR_TICKS_PER_FRAME = 6;
    // Move names: the boss's behaviour and its sprite sheets are matched up by these.
    static final String WEREBEAR_SWIPE = "swipe";
    static final String WEREBEAR_COMBO = "combo";
    static final String WEREBEAR_SLAM = "slam";
    static final String WEREBEAR_LEAP = "leap";
    static final String WEREBEAR_ROAR = "roar";
    static final String SHOCKWAVE = "shockwave";
    // Every claw blow hits a strip 28 px across that runs 40 px (1.25 tiles) past the boss's
    // edge toward where the player was when it aimed, so stepping sideways dodges it.
    private static final double CLAW_REACH = 40;
    private static final double CLAW_STRIP_WIDTH = 28;
    // Swipe (9 frames): the claw lands on frame 5 for 3.
    private static final int SWIPE_DAMAGE = 3;
    static final int SWIPE_STRIKE_TICKS = 30;
    static final int SWIPE_TICKS = 54;
    // Lunge combo (13 frames), for a player up to 4 tiles away: a claw on frame 4, then a
    // straight dash at three times its speed from frame 5 at where the player was after that
    // claw (about 3.3 tiles at wave 5), and a second claw on frame 9; each hits for 2.
    private static final int COMBO_DAMAGE = 2;
    private static final double COMBO_RANGE = 4 * TILE_SIZE;
    static final int COMBO_FIRST_STRIKE_TICKS = 24;
    private static final int COMBO_LUNGE_START_TICKS = 30;
    static final int COMBO_SECOND_STRIKE_TICKS = 54;
    static final int COMBO_TICKS = 78;
    private static final int COMBO_LUNGE_STEPS_PER_TICK = 3;
    // Ground slam (9 frames): on frame 5 it sends a 40 px shockwave along the ground at 5 px a
    // tick, up to 10 tiles, toward where the player is; it hits for 4. Walls stop it.
    static final int SLAM_STRIKE_TICKS = 30;
    static final int SLAM_TICKS = 54;
    private static final double SHOCKWAVE_SIZE = 40;
    private static final double SHOCKWAVE_SPEED = 5;
    private static final double SHOCKWAVE_RANGE = 10 * TILE_SIZE;
    private static final int SHOCKWAVE_DAMAGE = 4;
    // Leap, for a player 5 to 10 tiles away: a 0.2 s crouch, a 0.6 s jump (48 px high at its
    // peak) to just beside where the player was, and a 0.3 s recovery. Its landing spot, 16 px
    // wider on every side, is shown from the crouch on; still standing there on landing costs 2.
    private static final int LEAP_DAMAGE = 2;
    private static final double LEAP_LANDING_PADDING = 16;
    private static final int LEAP_CROUCH_TICKS = 12;
    private static final int LEAP_FLIGHT_TICKS = 36;
    private static final int LEAP_RECOVERY_TICKS = 18;
    private static final double LEAP_PEAK_HEIGHT = 48;
    private static final double LEAP_MIN_GAP = 5 * TILE_SIZE;
    private static final double LEAP_MAX_GAP = 10 * TILE_SIZE;
    // Calm: swipe or combo every 2 s, slam every 5 s, leap every 6 s, and a 0.5 s pause after
    // every move. At half health it roars (its 4-frame hurt animation) and enrages: 30% faster,
    // swipe or combo every 1.2 s, slam every 3.5 s, leap every 4 s, and a 0.3 s pause.
    private static final int WEREBEAR_ATTACK_COOLDOWN_TICKS = 120;
    private static final int WEREBEAR_SLAM_COOLDOWN_TICKS = 300;
    private static final int WEREBEAR_LEAP_COOLDOWN_TICKS = 360;
    private static final int WEREBEAR_LOCKOUT_TICKS = 30;
    private static final int ENRAGED_ATTACK_COOLDOWN_TICKS = 72;
    private static final int ENRAGED_SLAM_COOLDOWN_TICKS = 210;
    private static final int ENRAGED_LEAP_COOLDOWN_TICKS = 240;
    private static final int ENRAGED_LOCKOUT_TICKS = 18;
    private static final double ENRAGE_HEALTH_SHARE = 0.5;
    private static final double ENRAGED_SPEED_MULTIPLIER = 1.3;
    static final int ROAR_TICKS = 24;
    // From wave 4 on, each mob is an archer 35% of the time, an orc 25%, and otherwise a slime.
    // Both chances then grow 2.5 points every wave until archers reach 50% and orcs 40% (from
    // wave 10), so the game keeps getting harder while at least 10% of mobs stay slimes.
    private static final double ARCHER_START_CHANCE = 0.35;
    private static final double ARCHER_CAP_CHANCE = 0.50;
    private static final double ORC_START_CHANCE = 0.25;
    private static final double ORC_CAP_CHANCE = 0.40;
    private static final double CHANCE_GROWTH_PER_WAVE = 0.025;
    // Waves spawn just off-screen: 1 to 5 tiles past the edge of the view centred on the player,
    // so they arrive quickly wherever the player is in the dungeon.
    private static final double SPAWN_OFFSCREEN_MARGIN = TILE_SIZE;
    private static final double SPAWN_OFFSCREEN_BAND = 4 * TILE_SIZE;
    // Fallback for maps that fit on one screen (nothing is off-screen): random spots 16 to 80 px
    // in from the world's edge, at least 192 px (6 tiles) from the player.
    private static final double SPAWN_EDGE_MARGIN = 16;
    private static final double SPAWN_BAND_DEPTH = 64;
    private static final double SPAWN_MIN_PLAYER_DISTANCE = 192;
    private static final int SPAWN_CANDIDATES = 200;
    // Living mobs keep at least this many pixels between each other so they never stack.
    private static final double ENEMY_SPACING = 2;
    // A hit knocks the player one tile (32 px) away from the blow over 12 ticks (0.2 s), during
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
    private static final int METEOR_DAMAGE = 1;
    private static final double METEOR_RADIUS = 240;
    // Independent initial copy of the current Fireball footprint; combat owns later tuning.
    private static final double METEOR_SPLASH_SIZE = 3 * TILE_SIZE;
    private static final int METEOR_DURATION_TICKS = 360;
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
        // is read once and shared by rendering, spawn validation and the game rules.
        MapDataAccessInterface maps = new CachingMapDataAccessObject(
                new FileMapDataAccessObject(MapBuilder.standardTileTypes(), TILE_SIZE));
        MapLayer mapLayer = new MapBuilder().build(maps, STARTING_MAP, TILE_SIZE,
                message -> GameWindow.showStartupError(message));
        if (mapLayer == null) {
            return;
        }
        TileMap terrain = loadStartingTerrain(maps);
        if (terrain == null) {
            return;
        }
        InMemoryEnemyWaveDataAccessObject session;
        try {
            session = createSession(STARTING_MAP, terrain);
        } catch (IllegalArgumentException error) {
            GameWindow.showStartupError(error.getMessage());
            return;
        }
        Player player = session.getPlayer();

        // Interface adapters + use case
        GameViewModel viewModel = new GameViewModel(
                new GameState((int) player.getX(), (int) player.getY(), player.getSize(),
                        PlayerAnimation.IDLE, player.isFacingLeft(), 0, player.getHealth(),
                        player.getMaxHealth()));
        final GameController controller = createMovementController(player, terrain, viewModel);

        // Raise a Shield: the same shield the mob waves ask to absorb their blows and missiles,
        // and the cast guard asks before every cast.
        InMemoryShieldDataAccessObject shieldData = createShieldData(session);
        ShieldViewModel shieldViewModel = new ShieldViewModel();
        final ShieldController shieldController = new ShieldController(
                new RaiseShieldInteractor(shieldData, new ShieldPresenter(shieldViewModel)));

        // Generate Mob Waves: shares the same player object, so enemies chase where it really is.
        // A defeated mob stays exactly as long as the longest death animation takes to play once.
        Map<String, EnemySprite> mobSprites = createMobSprites();
        int defeatTicks = 0;
        for (EnemySprite sprite : mobSprites.values()) {
            defeatTicks = Math.max(defeatTicks, sprite.getDeathAnimationTicks());
        }
        EnemyWaveViewModel enemyWaveViewModel = new EnemyWaveViewModel();
        final EnemyWaveController enemyWaveController = createWaveController(session, terrain,
                enemyWaveViewModel, defeatTicks, new Random(), createWaveRoster(new Random()));

        // Cast a Spell: shares the same player and enemy wave.
        CastSpellViewModel castSpellViewModel = new CastSpellViewModel();
        FireballSpell fireball = new FireballSpell();
        CrystalBurstSpell crystal = new CrystalBurstSpell();
        ProjectileConfiguration projectiles;
        MeteorShowerSprite meteorSprite;
        try {
            projectiles = createProjectileConfiguration(fireball, crystal);
            meteorSprite = new MeteorShowerSprite();
        } catch (IllegalArgumentException | IllegalStateException error) {
            GameWindow.showStartupError("Unable to configure spell visuals: " + error.getMessage());
            return;
        }
        final CastSpellConfiguration casting = createCastConfiguration(player,
                session.getEnemyWave(), terrain, castSpellViewModel, projectiles, shieldData);
        final CastSpellController castSpellController = casting.getController();
        ChainLightningSpell lightning = new ChainLightningSpell();

        // Frameworks: Swing window, input, loop
        final KeyboardInput keyboard = new KeyboardInput();
        final ShieldKey shieldKey = new ShieldKey();
        BossHealthBar bossBar = new BossHealthBar(SCREEN_WIDTH,
                Map.of(WEREBEAR, "werebear-face.png"));
        Map<String, MissileSprite> mobMissileSprites = Map.of(
                EnemyProjectile.DEFAULT_TYPE_ID, new ArrowSprite(),
                SHOCKWAVE, new ShockwaveSprite());
        EnemyWaveLayer enemyWaveLayer = new EnemyWaveLayer(enemyWaveViewModel, mobSprites,
                new EnemyHealthBar(), mobMissileSprites, bossBar);
        ProjectileLayer projectileLayer = new ProjectileLayer(castSpellViewModel,
                projectiles.getSprites());
        GamePanel panel = new GamePanel(viewModel, PlayerSprite.wizard(), mapLayer, enemyWaveLayer,
                projectileLayer, new PlayerHealthHud(), new HealEffectSprite(), SCREEN_WIDTH,
                SCREEN_HEIGHT);
        panel.setSpellPathLayer(new SpellPathLayer(castSpellViewModel,
                Map.of(lightning.getId(), new GoldSnapRenderer())));
        panel.setMeteorShowerLayer(new MeteorShowerLayer(castSpellViewModel, meteorSprite));
        panel.setShieldLayer(new ShieldLayer(shieldViewModel));
        if (terrain.getWidthInPixels() > SCREEN_WIDTH
                || terrain.getHeightInPixels() > SCREEN_HEIGHT) {
            panel.followPlayer();
        }
        panel.addKeyListener(keyboard);
        panel.addFocusListener(keyboard.focus());
        panel.addKeyListener(shieldKey);
        panel.addFocusListener(shieldKey.focus());
        panel.addKeyListener(new HitboxOverlayKey(enemyWaveLayer));

        // Screens: the window opens on the main menu. End a Run and Save Run Card share the
        // same player and enemy wave, and keep the run in memory.
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        InMemoryRunDataAccessObject runData = new InMemoryRunDataAccessObject(player,
                session.getEnemyWave());
        RunResultsViewModel runResults = new RunResultsViewModel();
        ScreenDeck deck = buildScreens(screens, panel, runData, runResults);
        GameWindow window = new GameWindow(deck);
        DrawingFeature.installRecognition(panel,
                        new MouseCastInput(pointerCast(panel, castSpellController,
                                fireball.getId())),
                        casting.getAvailableSpellIds(), castSpellController::queueCast)
                .ifPresentOrElse(drawing -> drawing.watchWindow(window), () -> {
                    installDevelopmentSpellInputs(panel, castSpellController,
                            crystal.getId(), lightning.getId());
                });
        window.setVisible(true);
        deck.showActiveScreen();

        EndRunController endRunController = new EndRunController(new EndRunInteractor(runData,
                new EndRunPresenter(runResults, screens), GameLoop.TICKS_PER_SECOND));
        GameLoop loop = new GameLoop(controller, shieldController, shieldKey,
                enemyWaveController, castSpellController, endRunController, keyboard, panel);
        runLoopOnlyInArena(screens, loop);
    }

    /**
     * Builds the main menu, the arena, the pause menu and the death screen, and the use cases
     * that move between them: Play shows the arena, Escape in the arena pauses, Resume returns
     * to it, the end of a run shows the death screen, and Exit or Quit closes the game.
     *
     * @param screens    the shared active-screen state
     * @param arena      the game panel, shown as the GAME screen
     * @param runData    the current run, whose results the death screen saves as a card
     * @param runResults the finished run's results, shown on the death screen
     * @return the deck holding every screen, following {@code screens}
     */
    private static ScreenDeck buildScreens(ScreenViewModel screens, GamePanel arena,
                                           InMemoryRunDataAccessObject runData,
                                           RunResultsViewModel runResults) {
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
        deck.addOverlay(Screen.GAME_OVER, Screen.GAME,
                buildGameOverPanel(arena, runData, runResults, quitGame));
        return deck;
    }

    /**
     * Builds the death screen and the Save Run Card use case behind it: cards are rendered by
     * DevMiniTools from a snapshot of the arena, written to the local disk, and saved on a
     * background thread (which also does all the waiting for the render) so the window stays
     * responsive.
     *
     * @param arena      the game panel, captured for the card's background
     * @param runData    the current run, whose results go on the card
     * @param runResults the finished run's results to show
     * @param quitGame   the use case the Quit button runs
     * @return the death screen
     */
    private static GameOverPanel buildGameOverPanel(GamePanel arena,
                                                    InMemoryRunDataAccessObject runData,
                                                    RunResultsViewModel runResults,
                                                    QuitGameInteractor quitGame) {
        RunCardViewModel runCard = new RunCardViewModel();
        // Never follows redirects, so every request stays on the address the service gave.
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(RUN_CARD_CONNECT_SECONDS))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        RenderJobLimits limits = new RenderJobLimits(
                Duration.ofSeconds(RUN_CARD_REQUEST_SECONDS),
                Duration.ofSeconds(RUN_CARD_DEADLINE_SECONDS),
                Duration.ofMillis(RUN_CARD_POLL_MILLIS), RUN_CARD_MAX_POLLS);
        SaveRunCardInteractor saveRunCard = new SaveRunCardInteractor(runData,
                new DevMiniToolsRunCardRenderer(http,
                        URI.create(DevMiniToolsRunCardRenderer.ENDPOINT), limits),
                new LocalRunCardFileWriter(), new SaveRunCardPresenter(runCard));
        Executor cardWorker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "run-card");
            thread.setDaemon(true);
            return thread;
        });
        return new GameOverPanel(new GameOverController(saveRunCard, quitGame), runResults,
                runCard, new SwingRunCardDestinationChooser(),
                new ArenaSnapshot(arena, ArenaSnapshot.FALLBACK_RESOURCE), cardWorker);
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
     * Gives the shield use case, and the cast guard, the run's one shield: the same one the
     * mob waves ask to absorb their blows. Every run (new or continued) must build its shield
     * storage here, from its own session, or casting would not see the shield it blocks with.
     *
     * @param session the run's shared player, wave and shield
     * @return storage over the session's player and shield
     */
    static InMemoryShieldDataAccessObject createShieldData(
            InMemoryEnemyWaveDataAccessObject session) {
        return new InMemoryShieldDataAccessObject(session.getPlayer(), session.getShield());
    }

    /** Prepares the shared entities and checks the configured spawn before opening the window. */
    static InMemoryEnemyWaveDataAccessObject createSession(String mapName, TileMap terrain) {
        double x;
        double y;
        if (DUNGEON_MAP.equals(mapName)) {
            x = (double) DUNGEON_START_COLUMN * terrain.getTileSize();
            y = (double) DUNGEON_START_ROW * terrain.getTileSize();
        } else {
            x = (terrain.getWidthInPixels() - PLAYER_SIZE) / 2.0;
            y = (terrain.getHeightInPixels() - PLAYER_SIZE) / 2.0;
        }
        Player player = new Player(x, y, PLAYER_SIZE, PLAYER_SPEED, PLAYER_MAX_HEALTH);
        InMemoryEnemyWaveDataAccessObject session =
                new InMemoryEnemyWaveDataAccessObject(player, new EnemyWave(), terrain,
                        new Shield());
        if (!session.isWalkable(new Hitbox(x, y, PLAYER_SIZE, PLAYER_SIZE))) {
            throw new IllegalArgumentException("The wizard's starting position in " + mapName
                    + " must fit entirely on walkable ground.");
        }
        return session;
    }

    static GameController createMovementController(Player player, TileMap terrain,
                                                  GameViewModel viewModel) {
        return new GameController(new UpdateGameInteractor(player, terrain.getWidthInPixels(),
                terrain.getHeightInPixels(), new GamePresenter(viewModel)));
    }

    static EnemyWaveController createWaveController(InMemoryEnemyWaveDataAccessObject session,
                                                    TileMap terrain, EnemyWaveViewModel viewModel,
                                                    int defeatTicks, Random spawnRandom,
                                                    WaveRoster roster) {
        GenerateMobWavesInteractor generateMobWaves = new GenerateMobWavesInteractor(
                session, new EnemyWavePresenter(viewModel),
                new FirstAvailableSpawnPositionStrategy(
                        new NearPlayerSpawnPositionStrategy(spawnRandom, SCREEN_WIDTH,
                                SCREEN_HEIGHT, SPAWN_OFFSCREEN_MARGIN, SPAWN_OFFSCREEN_BAND,
                                SPAWN_CANDIDATES),
                        new RandomEdgeSpawnPositionStrategy(spawnRandom, SPAWN_EDGE_MARGIN,
                                SPAWN_BAND_DEPTH, SPAWN_MIN_PLAYER_DISTANCE, SPAWN_CANDIDATES)),
                new MobWaveSettings(ENEMIES_PER_WAVE, SLIME_WIDTH, SLIME_HEIGHT, SLIME_SPEED,
                        ENEMY_SPACING, defeatTicks, EXTRA_ENEMIES_PER_WAVE, MAX_ENEMIES_PER_WAVE,
                        HEAL_PER_WAVE, SPEED_GAIN_PER_WAVE, MAX_SPEED_GAIN),
                roster, new Knockback(KNOCKBACK_DISTANCE, KNOCKBACK_TICKS),
                // Mobs route around walls and water one map tile at a time.
                new FlowFieldChase(terrain.getTileSize(), terrain.getWidthInPixels(),
                        terrain.getHeightInPixels()),
                terrain.getWidthInPixels(), terrain.getHeightInPixels());
        return new EnemyWaveController(generateMobWaves);
    }

    static CastSpellController createCastController(Player player, EnemyWave wave, TileMap terrain,
                                                   CastSpellViewModel viewModel,
                                                   ProjectileConfiguration projectiles) {
        return createCastConfiguration(player, wave, terrain, viewModel, projectiles)
                .getController();
    }

    /**
     * Builds the cast registry for a player whose shield is never raised, such as in tests of
     * the spells alone. A real run passes its shield storage from {@link #createShieldData}
     * instead, so the shield it blocks with also stops casting.
     */
    static CastSpellConfiguration createCastConfiguration(Player player, EnemyWave wave,
            TileMap terrain, CastSpellViewModel viewModel, ProjectileConfiguration projectiles) {
        return createCastConfiguration(player, wave, terrain, viewModel, projectiles,
                new InMemoryShieldDataAccessObject(player, new Shield()));
    }

    /**
     * Builds the common registry without adding instant spells to projectile definitions.
     * Every spell is refused while the player's shield is up (Use Case 11).
     */
    static CastSpellConfiguration createCastConfiguration(Player player, EnemyWave wave,
            TileMap terrain, CastSpellViewModel viewModel, ProjectileConfiguration projectiles,
            ShieldStatusDataAccessInterface shieldStatus) {
        CastSpellPresenter presenter = new CastSpellPresenter(viewModel);
        InMemoryCastSpellDataAccessObject data =
                new InMemoryCastSpellDataAccessObject(player, wave);
        CastSpellInputBoundary projectileCaster =
                new CastSpellInteractor(data, presenter, projectiles.getCastDefinitions());
        Map<String, CastSpellInputBoundary> handlers = new HashMap<>();
        for (String id : projectiles.getCastDefinitions().keySet()) {
            handlers.put(id, projectileCaster);
        }
        ChainLightningSpell lightning = new ChainLightningSpell();
        // Lightning stops at walls and water, as mobs do.
        handlers.put(lightning.getId(), new ChainLightningCastInteractor(data,
                new TerrainLineOfSightDataAccessObject(terrain), presenter, lightning,
                new ChainLightningSettings(LIGHTNING_MAX_TARGETS, LIGHTNING_INITIAL_REACH,
                        LIGHTNING_AIM_TOLERANCE, LIGHTNING_JUMP_RANGE, LIGHTNING_DAMAGE)));
        MeteorShowerSpell meteor = new MeteorShowerSpell();
        MeteorShowerSettings meteorSettings = new MeteorShowerSettings(METEOR_RADIUS,
                METEOR_SPLASH_SIZE, METEOR_DAMAGE, METEOR_DURATION_TICKS,
                MeteorShowerSettings.referenceLandings());
        handlers.put(meteor.getId(), new CastMeteorShowerInteractor(data, presenter, meteor,
                meteorSettings));
        // No spell can be cast while the shield is up.
        for (Map.Entry<String, CastSpellInputBoundary> handler : handlers.entrySet()) {
            handler.setValue(new ShieldCastGuard(handler.getValue(), shieldStatus, presenter));
        }
        return new CastSpellConfiguration(handlers, presenter,
                new UpdateProjectilesInteractor(data, presenter, terrain.getWidthInPixels(),
                        terrain.getHeightInPixels(), projectiles.getImpactBehaviors()),
                new UpdateMeteorShowersInteractor(data, data, presenter,
                        terrain.getWidthInPixels(), terrain.getHeightInPixels()));
    }

    /** Adds temporary shortcuts only when the caller selected development casting mode. */
    static void installDevelopmentSpellInputs(GamePanel panel, CastSpellController controller,
                                              String crystalId, String lightningId) {
        CrystalCastInput crystal = new CrystalCastInput(panel,
                pointerCast(panel, controller, crystalId));
        panel.addKeyListener(crystal);
        panel.addFocusListener(crystal);
        ChainLightningCastInput lightning = new ChainLightningCastInput(panel,
                pointerCast(panel, controller, lightningId));
        panel.addKeyListener(lightning);
        panel.addFocusListener(lightning);
    }

    static BiConsumer<Integer, Integer> pointerCast(GamePanel panel, CastSpellController controller,
                                                    String spellId) {
        return (x, y) -> controller.queueScreenCast(spellId, panel.getDisplayedViewport(), x, y);
    }

    /**
     * Builds the game's wave line-up: slimes, then an archer in wave 2, an orc and an archer in
     * wave 3, then random mixes whose archer and orc odds grow every wave (see
     * {@link ScriptedWaveRoster}). Every fifth wave, one slime is replaced by the werebear boss
     * (see {@link BossWaveRoster}).
     *
     * @param random where the randomness for wave 4 on comes from
     * @return the roster with the game's three kinds of mob and its boss
     */
    static WaveRoster createWaveRoster(Random random) {
        EnemyKind slime = new EnemyKind(SLIME, SLIME_WIDTH, SLIME_HEIGHT, SLIME_SPEED,
                SLIME_HEALTH, new ContactBehavior(SLIME_DAMAGE, SLIME_COOLDOWN_TICKS));
        EnemyKind orc = new EnemyKind(ORC, ORC_WIDTH, ORC_HEIGHT, ORC_SPEED, ORC_HEALTH,
                new ReachSwingBehavior(ORC_DAMAGE, ORC_REACH, ORC_STRIKE_TICKS, ORC_SWING_TICKS,
                        ORC_COOLDOWN_TICKS));
        EnemyKind archer = new EnemyKind(ARCHER, ARCHER_WIDTH, ARCHER_HEIGHT, ARCHER_SPEED,
                ARCHER_HEALTH, new RangedBehavior(ARCHER_SHOOT_RANGE, ARCHER_RETREAT_RANGE,
                        ARCHER_RELEASE_TICKS, ARCHER_SHOT_TICKS, ARCHER_COOLDOWN_TICKS,
                        new ArrowShot(ARROW_DAMAGE, ARROW_SPEED, ARROW_SIZE)));
        WaveRoster ordinaryWaves = new ScriptedWaveRoster(slime, archer, orc, random,
                new MobOdds(ARCHER_START_CHANCE, CHANCE_GROWTH_PER_WAVE, ARCHER_CAP_CHANCE),
                new MobOdds(ORC_START_CHANCE, CHANCE_GROWTH_PER_WAVE, ORC_CAP_CHANCE));
        return new BossWaveRoster(ordinaryWaves, createWerebear(), slime, BOSS_WAVE_INTERVAL,
                WEREBEAR_HEALTH_PER_RETURN);
    }

    /**
     * Builds the werebear boss: its four moves, its enraged phase, its solid body (touching it
     * shoves the player), and the extra heal for clearing its wave.
     *
     * @return the boss kind, with its health for its first appearance
     */
    static EnemyKind createWerebear() {
        StrikeZone claw = new StrikeZone(CLAW_REACH, CLAW_STRIP_WIDTH);
        StrikeMove swipe = new StrikeMove(WEREBEAR_SWIPE, SWIPE_DAMAGE, claw,
                SWIPE_STRIKE_TICKS, SWIPE_TICKS);
        LungeComboMove combo = new LungeComboMove(WEREBEAR_COMBO, COMBO_DAMAGE, claw,
                COMBO_FIRST_STRIKE_TICKS, COMBO_LUNGE_START_TICKS, COMBO_SECOND_STRIKE_TICKS,
                COMBO_TICKS, COMBO_LUNGE_STEPS_PER_TICK);
        SlamWaveMove slam = new SlamWaveMove(WEREBEAR_SLAM, SLAM_STRIKE_TICKS, SLAM_TICKS,
                new GroundWave(SHOCKWAVE, SHOCKWAVE_SIZE, SHOCKWAVE_SPEED, SHOCKWAVE_RANGE,
                        SHOCKWAVE_DAMAGE));
        LeapMove leap = new LeapMove(WEREBEAR_LEAP, LEAP_DAMAGE, LEAP_LANDING_PADDING,
                LEAP_CROUCH_TICKS, LEAP_FLIGHT_TICKS, LEAP_RECOVERY_TICKS, LEAP_PEAK_HEIGHT);
        EnrageRule enrage = new EnrageRule(ENRAGE_HEALTH_SHARE, ENRAGED_SPEED_MULTIPLIER,
                new BossPace(ENRAGED_ATTACK_COOLDOWN_TICKS, ENRAGED_SLAM_COOLDOWN_TICKS,
                        ENRAGED_LEAP_COOLDOWN_TICKS, ENRAGED_LOCKOUT_TICKS),
                new RoarMove(WEREBEAR_ROAR, ROAR_TICKS));
        BossBehavior moves = new BossBehavior(swipe, combo, slam, leap,
                new BossRanges(COMBO_RANGE, LEAP_MIN_GAP, LEAP_MAX_GAP),
                new BossPace(WEREBEAR_ATTACK_COOLDOWN_TICKS, WEREBEAR_SLAM_COOLDOWN_TICKS,
                        WEREBEAR_LEAP_COOLDOWN_TICKS, WEREBEAR_LOCKOUT_TICKS),
                enrage);
        return new EnemyKind(WEREBEAR, WEREBEAR_WIDTH, WEREBEAR_HEIGHT, WEREBEAR_SPEED,
                WEREBEAR_HEALTH, new ShovingBehavior(moves), true, BOSS_CLEAR_HEAL);
    }

    /**
     * Loads the artwork for each kind of mob, by type ID.
     *
     * @return the sprites for the slime, the armored orc, the skeleton archer and the werebear;
     *     every one flinches with its hurt animation when hurt
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    static Map<String, EnemySprite> createMobSprites() {
        String orc = "/sprites/enemy/orc/armored-orc-";
        String archer = "/sprites/enemy/skeleton-archer/skeleton-archer-";
        String werebear = "/sprites/enemy/werebear/werebear-";
        // The werebear has a sheet per move; its leap plays its walk (a running jump) and its
        // roar its hurt animation.
        Map<String, String> werebearMoves = Map.of(
                WEREBEAR_SWIPE, werebear + "swipe.png",
                WEREBEAR_COMBO, werebear + "combo.png",
                WEREBEAR_SLAM, werebear + "slam.png",
                WEREBEAR_LEAP, werebear + "walk.png",
                WEREBEAR_ROAR, werebear + "hurt.png");
        return Map.of(
                SLIME, new SlimeSprite(),
                ORC, new EnemySprite(orc + "idle.png", orc + "walk.png", orc + "attack.png",
                        orc + "hurt.png", orc + "death.png", ORC_TICKS_PER_FRAME),
                ARCHER, new EnemySprite(archer + "idle.png", archer + "walk.png",
                        archer + "attack.png", archer + "hurt.png", archer + "death.png",
                        ARCHER_TICKS_PER_FRAME),
                WEREBEAR, new EnemySprite(werebear + "idle.png", werebear + "walk.png", null,
                        werebearMoves, werebear + "hurt.png", werebear + "death.png",
                        WEREBEAR_TICKS_PER_FRAME));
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
     * Gets the starting terrain shared by movement, waves and spells. MapBuilder has already
     * loaded it through the same caching source, so this returns that map without reading the
     * file again.
     *
     * @param maps the shared map source that MapBuilder used
     * @return the terrain, or {@code null} after reporting an error
     */
    private static TileMap loadStartingTerrain(MapDataAccessInterface maps) {
        try {
            return maps.load(STARTING_MAP);
        } catch (MapLoadingException error) {
            GameWindow.showStartupError(error.getMessage());
            return null;
        }
    }
}
