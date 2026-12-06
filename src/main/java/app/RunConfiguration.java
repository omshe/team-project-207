package app;

import data_access.InMemoryEnemyWaveDataAccessObject;
import data_access.InMemoryRunDataAccessObject;
import data_access.InMemoryShieldDataAccessObject;
import entity.Player;
import entity.RunTimer;
import entity.TileMap;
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
import interface_adapter.run.RunTimingController;
import interface_adapter.shield.ShieldController;
import interface_adapter.shield.ShieldPresenter;
import interface_adapter.shield.ShieldViewModel;
import interface_adapter.sound.CastSoundPresenter;
import interface_adapter.sound.ImpactSoundPresenter;
import interface_adapter.sound.MeteorSoundPresenter;
import interface_adapter.sound.PlayerSoundPresenter;
import interface_adapter.sound.ShieldSoundPresenter;
import interface_adapter.sound.SoundViewModel;
import interface_adapter.sound.WaveSoundPresenter;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;
import use_case.generate_mob_waves.WaveRoster;
import use_case.raise_shield.RaiseShieldInteractor;
import use_case.save_run.CurrentRunProgress;
import use_case.save_run.SaveRunProgressAccessInterface;
import use_case.shared.MonotonicTimeSource;
import use_case.shared.RunDefeatOutputBoundary;
import use_case.shared.RunTimingInteractor;
import view.KeyboardInput;
import view.ShieldKey;

/**
 * Assembles isolated controllers, presentation, and timing around one shared player and wave.
 * Each sound presenter passes its results on to the presenter that draws them and announces
 * what should be heard (see {@link AudioFeature}).
 */
final class RunConfiguration {
    private final InMemoryEnemyWaveDataAccessObject session;
    private final GameViewModel gameViewModel;
    private final EnemyWaveViewModel waveViewModel = new EnemyWaveViewModel();
    private final CastSpellViewModel castViewModel = new CastSpellViewModel();
    private final ShieldViewModel shieldViewModel = new ShieldViewModel();
    private final ShieldController shield;
    private final GameController movement;
    private final EnemyWaveController waves;
    private final CastSpellConfiguration casting;
    private final RunTimingController timing;
    private final SaveRunProgressAccessInterface progress;
    private final InMemoryRunDataAccessObject runData;
    private final SoundViewModel sounds;

    RunConfiguration(String runId, long elapsedMillis, InMemoryEnemyWaveDataAccessObject session,
                     TileMap terrain, ProjectileConfiguration projectiles, int defeatTicks,
                     Random spawnRandom, WaveRoster roster, MonotonicTimeSource clock) {
        this(runId, elapsedMillis, session, terrain, projectiles, defeatTicks,
                spawnRandom, roster, clock, null);
    }

    /** Assembles a silent run: nothing listens to its sound cues. */
    RunConfiguration(String runId, long elapsedMillis, InMemoryEnemyWaveDataAccessObject session,
                     TileMap terrain, ProjectileConfiguration projectiles, int defeatTicks,
                     Random spawnRandom, WaveRoster roster, MonotonicTimeSource clock,
                     RunDefeatOutputBoundary defeat) {
        this(runId, elapsedMillis, session, terrain, projectiles, defeatTicks, spawnRandom,
                roster, clock, defeat, new SoundViewModel());
    }

    /** Assembles a run whose sound presenters announce cues on {@code sounds}. */
    RunConfiguration(String runId, long elapsedMillis, InMemoryEnemyWaveDataAccessObject session,
                     TileMap terrain, ProjectileConfiguration projectiles, int defeatTicks,
                     Random spawnRandom, WaveRoster roster, MonotonicTimeSource clock,
                     RunDefeatOutputBoundary defeat, SoundViewModel sounds) {
        this.sounds = sounds;
        this.session = session;
        Player player = session.getPlayer();
        gameViewModel = new GameViewModel(new GameState((int) player.getX(), (int) player.getY(),
                player.getSize(), PlayerAnimation.IDLE, player.isFacingLeft(), 0,
                player.getHealth(), player.getMaxHealth()));
        RunTimer timer = new RunTimer(elapsedMillis);
        timing = new RunTimingController(new RunTimingInteractor(player, timer, clock, defeat));
        progress = new CurrentRunProgress(runId, player, session.getEnemyWave(), timer);
        runData = new InMemoryRunDataAccessObject(player, session.getEnemyWave(), timer);
        movement = Main.createMovementController(player, terrain,
                new PlayerSoundPresenter(new GamePresenter(gameViewModel), sounds));
        waves = Main.createWaveController(session, terrain,
                new WaveSoundPresenter(new EnemyWavePresenter(waveViewModel), sounds,
                        AudioFeature.attackSoundTicks()),
                defeatTicks, spawnRandom, roster);
        InMemoryShieldDataAccessObject shieldData = Main.createShieldData(session);
        shield = new ShieldController(new RaiseShieldInteractor(shieldData,
                new ShieldSoundPresenter(new ShieldPresenter(shieldViewModel), sounds)));
        CastSpellPresenter castPresenter = new CastSpellPresenter(castViewModel);
        casting = Main.createCastConfiguration(player, session.getEnemyWave(), terrain,
                new CastPresenters(new CastSoundPresenter(castPresenter, sounds),
                        new ImpactSoundPresenter(castPresenter, sounds),
                        new MeteorSoundPresenter(castPresenter, sounds)),
                projectiles, shieldData);
        new EnemyWavePresenter(waveViewModel).prepareSuccessView(new GenerateMobWavesOutputData(
                session.getEnemyWave().getWaveNumber(), List.of(), List.of(), 0));
    }

    GameLoop createLoop(KeyboardInput keyboard, JPanel panel) {
        return createLoop(keyboard, new ShieldKey(), panel);
    }

    GameLoop createLoop(KeyboardInput keyboard, ShieldKey shieldKey, JPanel panel) {
        return createLoop(keyboard, shieldKey, panel, null);
    }

    /** Builds the run's loop; endRun, if given, ends the run once timing has counted a tick. */
    GameLoop createLoop(KeyboardInput keyboard, ShieldKey shieldKey, JPanel panel,
                        EndRunController endRun) {
        return new GameLoop(movement, shield, shieldKey, waves, casting.getController(),
                keyboard, panel, timing, endRun);
    }

    ShieldViewModel getShieldViewModel() {
        return shieldViewModel;
    }

    InMemoryEnemyWaveDataAccessObject getSession() {
        return session;
    }

    GameViewModel getGameViewModel() {
        return gameViewModel;
    }

    EnemyWaveViewModel getWaveViewModel() {
        return waveViewModel;
    }

    CastSpellViewModel getCastViewModel() {
        return castViewModel;
    }

    CastSpellConfiguration getCasting() {
        return casting;
    }

    SaveRunProgressAccessInterface getProgress() {
        return progress;
    }

    /** Returns where this run's sound presenters announce cues, for its drawing's fizzles. */
    SoundViewModel getSounds() {
        return sounds;
    }

    /** Returns this run's data for End a Run and Save Run Card, over the same clock as saves. */
    InMemoryRunDataAccessObject getRunData() {
        return runData;
    }
}
