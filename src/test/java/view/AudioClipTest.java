package view;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Checks that broken sound resources fail at load, and that a real clip can be driven when this
 * computer has audio output (the build machine may not, so that part is skipped there).
 */
class AudioClipTest {
    @Test
    void missingFileFailsAtLoad() {
        assertThrows(IllegalStateException.class,
                () -> AudioClip.load("/audio/sfx/no-such-sound.wav", 1));
    }

    @Test
    void fileThatIsNotAudioFailsAtLoad() {
        assertThrows(IllegalStateException.class, () -> AudioClip.load("/maps/level1.txt", 1));
    }

    @Test
    void loadedClipCanBeDrivenSilently() {
        Optional<AudioClip> loaded = AudioClip.load("/audio/sfx/enemy-hurt.wav", 1);
        assumeTrue(loaded.isPresent(), "no audio output on this machine");
        AudioClip clip = loaded.get();

        clip.setVolume(0);
        clip.play();
        clip.loop();
        clip.setVolume(2);
        clip.setVolume(0);
        clip.stop();
        clip.stop();
    }
}
