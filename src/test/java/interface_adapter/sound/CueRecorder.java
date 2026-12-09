package interface_adapter.sound;

import java.util.ArrayList;
import java.util.List;

/** Test helper: a sound view model that remembers every cue announced on it, in order. */
final class CueRecorder {
    private final SoundViewModel sounds = new SoundViewModel();
    private final List<SoundCue> cues = new ArrayList<>();

    CueRecorder() {
        sounds.addPropertyChangeListener(event -> cues.add((SoundCue) event.getNewValue()));
    }

    SoundViewModel sounds() {
        return sounds;
    }

    /**
     * Returns the cues announced since the last call, and forgets them.
     *
     * @return the cues announced since the last call, in order
     */
    List<SoundCue> take() {
        List<SoundCue> taken = List.copyOf(cues);
        cues.clear();
        return taken;
    }
}
