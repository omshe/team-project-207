package interface_adapter.sound;

import java.util.Objects;

/**
 * One moment that should be heard: what happened, which spell, projectile or mob it happened
 * to, and, when that subject can do it in several ways, which way (such as which of a mob's
 * attacks). Two cues are equal when all three parts are equal, so a cue can key a table of
 * sounds.
 */
public final class SoundCue {
    private static final String NONE = "";

    private final SoundEvent event;
    private final String subjectId;
    private final String detailId;

    private SoundCue(SoundEvent event, String subjectId, String detailId) {
        this.event = Objects.requireNonNull(event);
        this.subjectId = Objects.requireNonNull(subjectId);
        this.detailId = Objects.requireNonNull(detailId);
    }

    /**
     * Creates a cue that is not about any one spell, projectile or mob.
     *
     * @param event what happened; must not be null
     * @return the cue, with no subject
     * @throws NullPointerException if {@code event} is null
     */
    public static SoundCue of(SoundEvent event) {
        return new SoundCue(event, NONE, NONE);
    }

    /**
     * Creates a cue about one spell, projectile or mob.
     *
     * @param event     what happened; must not be null
     * @param subjectId the ID of the spell, projectile type or mob type it happened to, such as
     *                  {@code "slime"}; must not be null or blank
     * @return the cue, with no detail
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if {@code subjectId} is blank
     */
    public static SoundCue of(SoundEvent event, String subjectId) {
        requireNotBlank(subjectId, "subject");
        return new SoundCue(event, subjectId, NONE);
    }

    /**
     * Creates a cue about one way a spell, projectile or mob did something, such as the
     * werebear's slam among its attacks.
     *
     * @param event     what happened; must not be null
     * @param subjectId the ID of the spell, projectile type or mob type it happened to; must not
     *                  be null or blank
     * @param detailId  which way it happened, such as the name of the attack; must not be null
     *                  or blank
     * @return the cue
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if {@code subjectId} or {@code detailId} is blank
     */
    public static SoundCue of(SoundEvent event, String subjectId, String detailId) {
        requireNotBlank(subjectId, "subject");
        requireNotBlank(detailId, "detail");
        return new SoundCue(event, subjectId, detailId);
    }

    private static void requireNotBlank(String id, String part) {
        if (id.isBlank()) {
            throw new IllegalArgumentException("A cue's " + part + " must not be blank");
        }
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
     * Returns which way the subject did it, such as the name of a mob's attack.
     *
     * @return the detail's ID, or an empty string if the cue has no detail
     */
    public String getDetailId() {
        return detailId;
    }

    /**
     * Returns the same moment for the same subject, without its detail. A player uses it as the
     * first fallback when a detail has no sound of its own, for example any attack of the orc.
     *
     * @return a cue with the same event and subject and no detail; this cue if it already has
     *     none
     */
    public SoundCue withoutDetail() {
        if (detailId.isEmpty()) {
            return this;
        }
        return new SoundCue(event, subjectId, NONE);
    }

    /**
     * Returns the same moment without its subject or detail. A player uses it as the last
     * fallback when a subject has no sound of its own, for example a new mob's defeat.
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
        return event == cue.event && subjectId.equals(cue.subjectId)
                && detailId.equals(cue.detailId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(event, subjectId, detailId);
    }

    @Override
    public String toString() {
        if (subjectId.isEmpty()) {
            return event.toString();
        }
        if (detailId.isEmpty()) {
            return event + "(" + subjectId + ")";
        }
        return event + "(" + subjectId + "/" + detailId + ")";
    }
}
