package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Checks that cues compare by event and subject and fall back to their bare event. */
class SoundCueTest {
    @Test
    void cuesWithTheSameEventAndSubjectAreEqual() {
        SoundCue first = SoundCue.of(SoundEvent.ENEMY_DEFEATED, "slime");
        SoundCue second = SoundCue.of(SoundEvent.ENEMY_DEFEATED, "slime");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, SoundCue.of(SoundEvent.ENEMY_DEFEATED, "armored_orc"));
        assertNotEquals(first, SoundCue.of(SoundEvent.ENEMY_HURT, "slime"));
    }

    @Test
    void withoutSubjectKeepsOnlyTheEvent() {
        SoundCue cue = SoundCue.of(SoundEvent.SPELL_CAST, "fireball");

        assertEquals(SoundCue.of(SoundEvent.SPELL_CAST), cue.withoutSubject());
        assertEquals("", cue.withoutSubject().getSubjectId());
        assertEquals("fireball", cue.getSubjectId());
    }

    @Test
    void cueWithoutSubjectIsItsOwnFallback() {
        SoundCue cue = SoundCue.of(SoundEvent.WAVE_STARTED);

        assertSame(cue, cue.withoutSubject());
    }

    @Test
    void blankSubjectsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SoundCue.of(SoundEvent.ENEMY_HURT, " "));
        assertThrows(NullPointerException.class, () -> SoundCue.of(null));
    }
}
