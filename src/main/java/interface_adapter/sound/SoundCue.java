package interface_adapter.sound;

import java.util.Objects;

/**
 * One moment that should be heard: what happened, and which spell, projectile or mob it
 * happened to. Two cues are equal when both parts are equal, so a cue can key a table of sounds.
 */
public final class SoundCue {
    private static final String NO_SUBJECT = "";

    private final SoundEvent event;
    private final String subjectId;

    private SoundCue(SoundEvent event, String subjectId) {
        this.event = Objects.requireNonNull(event);
        this.subjectId = Objects.requireNonNull(subjectId);
    }

    /**
     * Creates a cue that is not about any one spell, projectile or mob.
     *
     * @param event what happened; must not be null
     * @return the cue, with no subject
     * @throws NullPointerException if {@code event} is null
     */
    public static SoundCue of(SoundEvent event) {
        return new SoundCue(event, NO_SUBJECT);
    }

    /**
     * Creates a cue about one spell, projectile or mob.
     *
     * @param event     what happened; must not be null
     * @param subjectId the ID of the spell, projectile type or mob type it happened to, such as
     *                  {@code "slime"}; must not be null or blank
     * @return the cue
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if {@code subjectId} is blank
     */
    public static SoundCue of(SoundEvent event, String subjectId) {
        if (subjectId.isBlank()) {
            throw new IllegalArgumentException("A cue's subject must not be blank");
        }
        return new SoundCue(event, subjectId);
    }

    /**
     * Returns what happened.
     *
     * @return the event; never null
     */
    public SoundEvent getEvent() {
        return event;
    }

    /**
     * Returns which spell, projectile type or mob type the cue is about.
     *
     * @return the subject's ID, or an empty string if the cue has no subject
     */
    public String getSubjectId() {
        return subjectId;
    }

    /**
     * Returns the same moment without its subject. A player uses it as the fallback when a
     * subject has no sound of its own, for example a new mob's defeat.
     *
     * @return a cue with the same event and no subject; this cue if it already has none
     */
    public SoundCue withoutSubject() {
        if (subjectId.isEmpty()) {
            return this;
        }
        return of(event);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        SoundCue cue = (SoundCue) other;
        return event == cue.event && subjectId.equals(cue.subjectId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(event, subjectId);
    }

    @Override
    public String toString() {
        if (subjectId.isEmpty()) {
            return event.toString();
        }
        return event + "(" + subjectId + ")";
    }
}
