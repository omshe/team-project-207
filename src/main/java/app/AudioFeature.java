package app;

import entity.ChainLightningSpell;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
import entity.MeteorShowerSpell;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import view.AudioClip;
import view.MusicPlayer;
import view.MusicTrack;
import view.SoundEffect;
import view.SoundEffectPlayer;

/**
 * The game's sound sheet: which file plays for each spell, mob, hit and screen, and which music
 * plays where. {@code Main} calls {@link #load} once at startup to read every file, and the
 * application calls {@link #connect} to play them for its screens and sound cues.
 *
 * <p>The files are CC0 chiptune music and 8-bit sound effects by Juhani Junkala, plus a boss
 * warning siren made for this game, under {@code src/main/resources/audio} (see
 * {@code audio/CREDITS.md} there). To change a sound,
 * replace its file or point its cue at another file below. If this computer has no audio output
 * Java can use, the game runs silently.
 */
final class AudioFeature {
    static final String SFX = "/audio/sfx/";
    static final String MUSIC = "/audio/music/";
    static final String MENU_THEME = MUSIC + "menu-theme.wav";
    static final String ARENA_THEME = MUSIC + "arena-theme.wav";
    static final String DEATH_THEME = MUSIC + "death-theme.wav";

    // The music is mastered much louder than the sound effects (about -9 dB RMS against -11 to
    // -19 dB), so it plays at 40% (about -8 dB) to sit under them. The death theme is quieter to
    // start with (-12 dB RMS), so it plays at 60%.
    private static final double THEME_VOLUME = 0.4;
    private static final double DEATH_THEME_VOLUME = 0.6;
    private static final double SOUND_EFFECT_VOLUME = 1.0;
    // A move's first tick; the werebear's roar sounds as soon as it starts.
    private static final int MOVE_START_TICK = 0;

    private final Map<SoundCue, SoundEffect> cueSounds;
    private final Map<Screen, SoundEffect> screenSounds;
    private final Map<Screen, MusicTrack> screenTracks;

    private AudioFeature(Map<SoundCue, SoundEffect> cueSounds,
                         Map<Screen, SoundEffect> screenSounds,
                         Map<Screen, MusicTrack> screenTracks) {
        this.cueSounds = Map.copyOf(cueSounds);
        this.screenSounds = Map.copyOf(screenSounds);
        this.screenTracks = Map.copyOf(screenTracks);
    }

    /**
     * Returns the sound file for each cue. A cue without a subject is the fallback for its
     * event, so a new spell, projectile or mob still makes a sound until it gets its own.
     *
     * @return classpath paths of WAV files, by cue
     */
    static Map<SoundCue, String> soundEffectFiles() {
        Map<SoundCue, String> files = new HashMap<>();
        // Spells: each has its own cast sound; a refused cast, or a drawing that is not
        // recognized, fizzles.
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new FireballSpell().getId()),
                SFX + "spell-fireball-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new CrystalBurstSpell().getId()),
                SFX + "spell-crystal-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new ChainLightningSpell().getId()),
                SFX + "spell-lightning-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new MeteorShowerSpell().getId()),
                SFX + "spell-meteor-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST), SFX + "spell-crystal-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_FAILED), SFX + "spell-fizzle.wav");
        // Projectiles hitting an enemy: the fireball blast, the crystal core shattering, a shard.
        files.put(SoundCue.of(SoundEvent.PROJECTILE_IMPACT, Main.FIREBALL_TYPE),
                SFX + "spell-fireball-impact.wav");
        files.put(SoundCue.of(SoundEvent.PROJECTILE_IMPACT, Main.CRYSTAL_CORE_TYPE),
                SFX + "spell-crystal-shatter.wav");
        files.put(SoundCue.of(SoundEvent.PROJECTILE_IMPACT, Main.CRYSTAL_SHARD_TYPE),
                SFX + "spell-crystal-shard-impact.wav");
        files.put(SoundCue.of(SoundEvent.PROJECTILE_IMPACT),
                SFX + "spell-crystal-shard-impact.wav");
        // Each meteor of a shower striking the ground.
        files.put(SoundCue.of(SoundEvent.METEOR_IMPACT), SFX + "spell-meteor-impact.wav");
        // Mobs: one hurt sound for all, a defeat sound per kind, and the orc's and archer's
        // attacks (the slime only bumps into the player, which the player's hurt sound covers).
        files.put(SoundCue.of(SoundEvent.ENEMY_HURT), SFX + "enemy-hurt.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.SLIME), SFX + "slime-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.ORC), SFX + "orc-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.ARCHER),
                SFX + "skeleton-archer-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.WEREBEAR),
                SFX + "werebear-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED), SFX + "slime-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ORC), SFX + "orc-axe-strike.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ARCHER),
                SFX + "skeleton-archer-arrow.wav");
        // The werebear: a claw for its swipe and both blows of its combo, a boom as its slam
        // sends the shockwave, a thud as it lands from its leap, and its roar as it enrages.
        files.put(werebearMove(Main.WEREBEAR_SWIPE), SFX + "werebear-claw.wav");
        files.put(werebearMove(Main.WEREBEAR_COMBO), SFX + "werebear-claw.wav");
        files.put(werebearMove(Main.WEREBEAR_SLAM), SFX + "werebear-slam.wav");
        files.put(werebearMove(Main.WEREBEAR_LEAP), SFX + "werebear-leap-landing.wav");
        files.put(werebearMove(Main.WEREBEAR_ROAR), SFX + "werebear-roar.wav");
        // The wave and the player. A wave that brings a boss sounds the boss warning siren
        // instead of the usual wave start.
        files.put(SoundCue.of(SoundEvent.WAVE_STARTED), SFX + "wave-started.wav");
        files.put(SoundCue.of(SoundEvent.BOSS_APPROACHING), SFX + "boss-warning.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_HEALED), SFX + "player-healed.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_HURT), SFX + "player-hurt.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_DEFEATED), SFX + "player-defeated.wav");
        // The shield going up, and absorbing a blow or a missile as it breaks.
        files.put(SoundCue.of(SoundEvent.SHIELD_RAISED), SFX + "shield-raise.wav");
        files.put(SoundCue.of(SoundEvent.SHIELD_BLOCKED), SFX + "shield-block.wav");
        return files;
    }

    /**
     * Returns the sound played when a screen appears: starting or resuming the run, and pausing.
     *
     * @return classpath paths of WAV files, by screen
     */
    static Map<Screen, String> screenSoundFiles() {
        return Map.of(
                Screen.GAME, SFX + "menu-start.wav",
                Screen.PAUSED, SFX + "menu-pause.wav");
    }

    /**
     * Returns the music each screen plays. The tutorial shares the main menu's theme, which
     * carries on without restarting between them. The pause menu has none, so the arena music
     * keeps playing quietly behind it; the death screen plays {@link #DEATH_THEME} from the
     * moment the player falls until the player leaves for the main menu.
     *
     * @return classpath paths of WAV files, by screen
     */
    static Map<Screen, String> screenMusicFiles() {
        return Map.of(
                Screen.MAIN_MENU, MENU_THEME,
                Screen.TUTORIAL, MENU_THEME,
                Screen.GAME, ARENA_THEME,
                Screen.GAME_OVER, DEATH_THEME);
    }

    /**
     * Returns the ticks of each mob attack on which its sound plays, matching the animations:
     * when the orc's axe lands, when the archer's arrow flies, and when each of the werebear's
     * blows lands (both claws of its combo), its slam sends the shockwave, its leap lands and its
     * roar starts.
     *
     * @return ticks into the attack, by the attack's cue (the orc's and the archer's cover all
     *     of their attacks)
     */
    static Map<SoundCue, Set<Integer>> attackSoundTicks() {
        return Map.of(
                SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ORC), Set.of(Main.ORC_STRIKE_TICKS),
                SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ARCHER),
                Set.of(Main.ARCHER_RELEASE_TICKS),
                werebearMove(Main.WEREBEAR_SWIPE), Set.of(Main.SWIPE_STRIKE_TICKS),
                werebearMove(Main.WEREBEAR_COMBO),
                Set.of(Main.COMBO_FIRST_STRIKE_TICKS, Main.COMBO_SECOND_STRIKE_TICKS),
                werebearMove(Main.WEREBEAR_SLAM), Set.of(Main.SLAM_STRIKE_TICKS),
                werebearMove(Main.WEREBEAR_LEAP),
                Set.of(Main.LEAP_CROUCH_TICKS + Main.LEAP_FLIGHT_TICKS),
                werebearMove(Main.WEREBEAR_ROAR), Set.of(MOVE_START_TICK));
    }

    /** Returns the cue for one of the werebear's moves. */
    private static SoundCue werebearMove(String move) {
        return SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.WEREBEAR, move);
    }

    /**
     * Loads every sound once. Sounds that cannot be loaded on this computer are left out, so
     * the game plays whatever it can and runs silently without audio output.
     *
     * @return the loaded sounds, ready to {@link #connect}; without music if this computer
     *     cannot play all of it
     * @throws IllegalStateException if a sound file is missing or is not audio Java can read
     */
    static AudioFeature load() {
        // A file used by several cues (such as a fallback) is loaded once and shared.
        Map<String, Optional<AudioClip>> loaded = new HashMap<>();
        Map<SoundCue, SoundEffect> cueSounds = new HashMap<>();
        for (Map.Entry<SoundCue, String> file : soundEffectFiles().entrySet()) {
            loaded.computeIfAbsent(file.getValue(),
                            path -> AudioClip.load(path, SOUND_EFFECT_VOLUME))
                    .ifPresent(clip -> cueSounds.put(file.getKey(), clip));
        }
        Map<Screen, SoundEffect> screenSounds = new HashMap<>();
        for (Map.Entry<Screen, String> file : screenSoundFiles().entrySet()) {
            loaded.computeIfAbsent(file.getValue(),
                            path -> AudioClip.load(path, SOUND_EFFECT_VOLUME))
                    .ifPresent(clip -> screenSounds.put(file.getKey(), clip));
        }
        // Screens that share a file share one track, so moving between them keeps its place.
        Map<String, Optional<AudioClip>> tracks = new HashMap<>();
        Map<Screen, MusicTrack> screenTracks = new EnumMap<>(Screen.class);
        for (Map.Entry<Screen, String> file : screenMusicFiles().entrySet()) {
            Optional<AudioClip> track = tracks.computeIfAbsent(file.getValue(),
                    path -> AudioClip.load(path, musicVolume(path)));
            if (track.isEmpty()) {
                return new AudioFeature(cueSounds, screenSounds, Map.of());
            }
            screenTracks.put(file.getKey(), track.get());
        }
        return new AudioFeature(cueSounds, screenSounds, screenTracks);
    }

    /**
     * Returns sounds that play nothing, for an application that must stay quiet, such as one
     * started by a test.
     *
     * @return an empty sound sheet
     */
    static AudioFeature silent() {
        return new AudioFeature(Map.of(), Map.of(), Map.of());
    }

    /**
     * Starts playing these sounds: sound effects follow the cues and screen changes from now on,
     * and the returned music player follows the active screen once started. Call it once.
     *
     * @param screens the active-screen state shared with the window
     * @param sounds  the cues announced by every run's sound presenters
     * @return the music player, not yet playing (call
     *     {@link MusicPlayer#playForActiveScreen()} once the window shows); empty if there is
     *     no music to play
     */
    Optional<MusicPlayer> connect(ScreenViewModel screens, SoundViewModel sounds) {
        // The player keeps itself alive through the listeners it registers.
        new SoundEffectPlayer(sounds, screens, cueSounds, screenSounds);
        if (screenTracks.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MusicPlayer(screens, screenTracks));
    }

    /** Returns how loud a music file plays at full volume (see the volumes above). */
    private static double musicVolume(String path) {
        if (DEATH_THEME.equals(path)) {
            return DEATH_THEME_VOLUME;
        }
        return THEME_VOLUME;
    }
}
