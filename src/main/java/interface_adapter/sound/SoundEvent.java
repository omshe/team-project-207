package interface_adapter.sound;

/**
 * The kinds of moment in a run that make a sound. A {@link SoundCue} pairs one with the spell,
 * projectile or mob it is about, when there is one.
 */
public enum SoundEvent {
    /** A spell was cast. The subject is the spell's ID, such as {@code "fireball"}. */
    SPELL_CAST,
    /**
     * A drawing did not become a spell (it was not recognized, or the cast was refused), so
     * the spell fizzles. No subject.
     */
    SPELL_FAILED,
    /** A projectile hit an enemy. The subject is the projectile's type ID. */
    PROJECTILE_IMPACT,
    /** A meteor from a meteor shower struck the ground, hitting enemies or not. No subject. */
    METEOR_IMPACT,
    /** A spell hurt an enemy without defeating it. The subject is the enemy's type ID. */
    ENEMY_HURT,
    /** An enemy was defeated. The subject is the enemy's type ID. */
    ENEMY_DEFEATED,
    /** An enemy's blow landed or its missile flew. The subject is the enemy's type ID. */
    ENEMY_ATTACK,
    /** A new wave of enemies started, with no boss in it. No subject. */
    WAVE_STARTED,
    /**
     * A new wave started with a boss in it, so the boss warning sounds in place of
     * {@link #WAVE_STARTED}. The subject is the boss's type ID, such as {@code "werebear"}.
     */
    BOSS_APPROACHING,
    /** The player regained health. No subject. */
    PLAYER_HEALED,
    /** The player lost health and is still standing. No subject. */
    PLAYER_HURT,
    /** The player's health reached 0. No subject. */
    PLAYER_DEFEATED,
    /** The player's shield went up. No subject. */
    SHIELD_RAISED,
    /** The player's shield absorbed an attack, and broke for a while. No subject. */
    SHIELD_BLOCKED
}
