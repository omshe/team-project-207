package view;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * A WAV file from the classpath, held in memory and played through Java Sound. It can play once
 * as a sound effect or loop as music.
 *
 * <p>Files are loaded from the classpath (for example {@code /audio/sfx/enemy-hurt.wav} under
 * {@code src/main/resources}), so the game finds them from Maven, IntelliJ or a jar. Java Sound
 * reads PCM WAV without extra libraries, which is why the game's audio is WAV and not MP3 or OGG.
 * Volume is set through the output's master gain; the rare output without one plays every clip
 * at its file volume.
 */
public final class AudioClip implements SoundEffect, MusicTrack {
    private static final double FULL_VOLUME = 1.0;
    private static final double DECIBELS_PER_TENFOLD = 20.0;

    private final Clip clip;
    private final double fileVolume;

    private AudioClip(Clip clip, double fileVolume) {
        this.clip = clip;
        this.fileVolume = fileVolume;
        setVolume(FULL_VOLUME);
    }

    /**
     * Loads a WAV file and gets it ready to play.
     *
     * @param resourcePath absolute classpath path of the WAV file, starting with {@code /}
     * @param fileVolume   how loud the file plays at full volume, from 0 to 1; use it to balance
     *                     loud music against the sound effects
     * @return the loaded clip, or empty if this computer has no audio output the game can use,
     *     in which case the game should run silently
     * @throws IllegalStateException if the file is missing or is not audio Java Sound can read,
     *                               so a broken resource fails at startup instead of going quiet
     */
    public static Optional<AudioClip> load(String resourcePath, double fileVolume) {
        try (InputStream resource = AudioClip.class.getResourceAsStream(resourcePath)) {
            if (resource == null) {
                throw new IllegalStateException("Sound not found on the classpath: "
                        + resourcePath);
            }
            AudioInputStream audio = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(resource));
            Clip clip = openClip(audio);
            if (clip == null) {
                return Optional.empty();
            }
            return Optional.of(new AudioClip(clip, fileVolume));
        } catch (UnsupportedAudioFileException exception) {
            throw new IllegalStateException("Not a sound Java can play: " + resourcePath,
                    exception);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read sound " + resourcePath, exception);
        }
    }

    /** Opens a clip on the default output, or returns null when there is none to use. */
    private static Clip openClip(AudioInputStream audio) throws IOException {
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException error) {
            return null;
        }
    }

    @Override
    public synchronized void play() {
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    @Override
    public synchronized void loop() {
        clip.stop();
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    @Override
    public synchronized void stop() {
        clip.stop();
    }

    @Override
    public synchronized void setVolume(double volume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        double level = Math.max(0, Math.min(FULL_VOLUME, volume)) * fileVolume;
        double decibels = gain.getMinimum();
        if (level > 0) {
            decibels = DECIBELS_PER_TENFOLD * Math.log10(level);
        }
        gain.setValue((float) Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels)));
    }
}
