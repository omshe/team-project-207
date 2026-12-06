package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Checks that cues compare by event, subject and detail, and fall back first to their subject
 * and then to their bare event.
 */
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

    @Test
    void cuesWithDifferentDetailsDiffer() {
        SoundCue slam = SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam");

        assertEquals(slam, SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam"));
        assertEquals(slam.hashCode(),
                SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam").hashCode());
        assertNotEquals(slam, SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "roar"));
        assertNotEquals(slam, SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear"));
        assertEquals("slam", slam.getDetailId());
        assertEquals("ENEMY_ATTACK(werebear/slam)", slam.toString());
    }

    @Test
    void withoutDetailKeepsTheEventAndSubject() {
        SoundCue slam = SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam");

        assertEquals(SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear"), slam.withoutDetail());
        assertEquals(SoundCue.of(SoundEvent.ENEMY_ATTACK), slam.withoutSubject());
    }

    @Test
    void cueWithoutDetailIsItsOwnFirstFallback() {
        SoundCue cue = SoundCue.of(SoundEvent.ENEMY_ATTACK, "armored_orc");

        assertSame(cue, cue.withoutDetail());
        assertEquals("", cue.getDetailId());
    }

    @Test
    void blankDetailsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", ""));
        assertThrows(IllegalArgumentException.class,
                () -> SoundCue.of(SoundEvent.ENEMY_ATTACK, " ", "slam"));
    }
}
