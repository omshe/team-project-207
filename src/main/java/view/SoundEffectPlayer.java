package view;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundViewModel;
import java.util.Map;

/**
 * Plays the sound effect for each cue the sound view model announces, and a sound when certain
 * screens appear (such as the pause menu).
 *
 * <p>A cue whose detail has no sound of its own plays its subject's sound, so any attack of
 * the orc plays the orc's attack sound. A cue whose subject has no sound of its own plays the
 * sound for its event in general, so a new kind of mob still makes the general defeat sound. A
 * cue with none of these plays nothing.
 */
public final class SoundEffectPlayer {
    private final Map<SoundCue, SoundEffect> cueSounds;
    private final Map<Screen, SoundEffect> screenSounds;

    /**
     * Creates the player and starts listening for cues and screen changes.
     *
     * @param sounds       the cues to play; must not be null
     * @param screens      the active screen to follow; must not be null
     * @param cueSounds    the sound for each cue; a cue without a detail is the fallback for
     *                     its subject, and a cue without a subject the fallback for its event.
     *                     The map is copied
     * @param screenSounds the sound played each time a screen becomes active; screens not listed
     *                     appear silently. The map is copied
     */
    public SoundEffectPlayer(SoundViewModel sounds, ScreenViewModel screens,
                             Map<SoundCue, SoundEffect> cueSounds,
                             Map<Screen, SoundEffect> screenSounds) {
        this.cueSounds = Map.copyOf(cueSounds);
        this.screenSounds = Map.copyOf(screenSounds);
        sounds.addPropertyChangeListener(event -> play((SoundCue) event.getNewValue()));
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> playFor((Screen) event.getNewValue()));
    }

    private void play(SoundCue cue) {
        SoundEffect sound = cueSounds.get(cue);
        if (sound == null) {
            sound = cueSounds.get(cue.withoutDetail());
        }
        if (sound == null) {
            sound = cueSounds.get(cue.withoutSubject());
        }
        if (sound != null) {
            sound.play();
        }
    }

    private void playFor(Screen screen) {
        SoundEffect sound = screenSounds.get(screen);
        if (sound != null) {
            sound.play();
        }
    }
}
