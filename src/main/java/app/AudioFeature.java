package app;

import entity.ChainLightningSpell;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import view.AudioClip;
import view.MusicPlayer;
import view.MusicTrack;
import view.SoundEffect;
import view.SoundEffectPlayer;

/**
 * The game's sound sheet: which file plays for each spell, mob, hit and screen, and which music
 * plays where. {@link #install} loads every file and connects the players to the screens and
 * the sound cues; {@code Main} starts the music once the window shows.
 *
 * <p>The files are CC0 chiptune music and 8-bit sound effects by Juhani Junkala, under
 * {@code src/main/resources/audio} (see {@code audio/CREDITS.md} there). To change a sound,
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

    private AudioFeature() {
    }

    /**
     * Returns the sound file for each cue. A cue without a subject is the fallback for its
     * event, so a new spell, projectile or mob still makes a sound until it gets its own.
     *
     * @return classpath paths of WAV files, by cue
     */
    static Map<SoundCue, String> soundEffectFiles() {
        Map<SoundCue, String> files = new HashMap<>();
        // Spells: each has its own cast sound; a refused cast fizzles.
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new FireballSpell().getId()),
                SFX + "spell-fireball-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new CrystalBurstSpell().getId()),
                SFX + "spell-crystal-cast.wav");
        files.put(SoundCue.of(SoundEvent.SPELL_CAST, new ChainLightningSpell().getId()),
                SFX + "spell-lightning-cast.wav");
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
        // Mobs: one hurt sound for all, a defeat sound per kind, and the orc's and archer's
        // attacks (the slime only bumps into the player, which the player's hurt sound covers).
        files.put(SoundCue.of(SoundEvent.ENEMY_HURT), SFX + "enemy-hurt.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.SLIME), SFX + "slime-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.ORC), SFX + "orc-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.ARCHER),
                SFX + "skeleton-archer-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_DEFEATED), SFX + "slime-defeated.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ORC), SFX + "orc-axe-strike.wav");
        files.put(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.ARCHER),
                SFX + "skeleton-archer-arrow.wav");
        // The wave and the player.
        files.put(SoundCue.of(SoundEvent.WAVE_STARTED), SFX + "wave-started.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_HEALED), SFX + "player-healed.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_HURT), SFX + "player-hurt.wav");
        files.put(SoundCue.of(SoundEvent.PLAYER_DEFEATED), SFX + "player-defeated.wav");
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
     * Returns the music each screen plays. The pause menu has none, so the arena music keeps
     * playing quietly behind it; once the player falls, {@link #DEATH_THEME} plays instead.
     *
     * @return classpath paths of WAV files, by screen
     */
    static Map<Screen, String> screenMusicFiles() {
        return Map.of(
                Screen.MAIN_MENU, MENU_THEME,
                Screen.GAME, ARENA_THEME);
    }

    /**
     * Returns the tick of each mob's attack on which its attack sound plays: when the orc's axe
     * lands and when the archer's arrow flies, matching their animations.
     *
     * @return ticks into the attack, by mob type ID
     */
    static Map<String, Integer> attackSoundTicks() {
        return Map.of(
                Main.ORC, Main.ORC_STRIKE_TICKS,
                Main.ARCHER, Main.ARCHER_RELEASE_TICKS);
    }

    /**
     * Loads every sound and connects the players: sound effects follow the cues and screen
     * changes from now on, and the returned music player follows the active screen once started.
     * Sounds that cannot be loaded on this computer are left out.
     *
     * @param screens the active-screen state shared with the window
     * @param sounds  the cues announced by the sound presenters
     * @return the music player, not yet playing (call
     *     {@link MusicPlayer#playForActiveScreen()} once the window shows); empty if this
     *     computer cannot play all of the music, in which case the game has no music
     * @throws IllegalStateException if a sound file is missing or is not audio Java can read
     */
    static Optional<MusicPlayer> install(ScreenViewModel screens, SoundViewModel sounds) {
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
        // The player keeps itself alive through the listeners it registers.
        new SoundEffectPlayer(sounds, screens, cueSounds, screenSounds);

        Map<Screen, MusicTrack> screenTracks = new EnumMap<>(Screen.class);
        for (Map.Entry<Screen, String> file : screenMusicFiles().entrySet()) {
            Optional<AudioClip> track = AudioClip.load(file.getValue(), THEME_VOLUME);
            if (track.isEmpty()) {
                return Optional.empty();
            }
            screenTracks.put(file.getKey(), track.get());
        }
        Optional<AudioClip> death = AudioClip.load(DEATH_THEME, DEATH_THEME_VOLUME);
        if (death.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MusicPlayer(screens, sounds, screenTracks, death.get()));
    }
}
