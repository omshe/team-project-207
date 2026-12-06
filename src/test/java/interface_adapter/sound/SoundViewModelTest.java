package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that every announced cue reaches the listeners, repeats included. */
class SoundViewModelTest {
    @Test
    void everyAnnouncementReachesListenersEvenWhenRepeated() {
        CueRecorder recorder = new CueRecorder();
        SoundCue hurt = SoundCue.of(SoundEvent.PLAYER_HURT);

        recorder.sounds().announce(hurt);
        recorder.sounds().announce(hurt);

        assertEquals(List.of(hurt, hurt), recorder.take());
    }

    @Test
    void removedListenersHearNothing() {
        SoundViewModel sounds = new SoundViewModel();
        List<Object> heard = new ArrayList<>();
        PropertyChangeListener listener = event -> heard.add(event.getNewValue());
        sounds.addPropertyChangeListener(listener);
        sounds.removePropertyChangeListener(listener);

        sounds.announce(SoundCue.of(SoundEvent.WAVE_STARTED));

        assertEquals(List.of(), heard);
    }

    @Test
    void nullCuesAreRejected() {
        assertThrows(NullPointerException.class, () -> new SoundViewModel().announce(null));
    }
}
