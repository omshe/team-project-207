package entity;

import java.util.Objects;

/**
 * Immutable identity, flight and damage settings for one kind of projectile.
 *
 * <p><b>Damage.</b> When a projectile of this kind hits an enemy, that enemy takes
 * {@link #getDamage()}. If {@link #getBlastSize()} is positive, the hit is a blast: every other
 * living enemy whose hitbox overlaps a {@code blastSize x blastSize} square centred on the point
 * of impact takes the same damage too. A blast size of 0 hurts only the enemy that was hit.
 */
public final class ProjectileDefinition {
    /** Damage used by the constructor that does not take one: enough to defeat a 1-health mob. */
    public static final int DEFAULT_DAMAGE = 1;

    private final Spell spell;
    private final String projectileTypeId;
    private final double speed;
    private final double width;
    private final double height;
    private final int damage;
    private final double blastSize;

    /**
     * Creates validated projectile settings that deal {@link #DEFAULT_DAMAGE} to the enemy hit
     * only (no blast).
     *
     * @param spell originating spell
     * @param projectileTypeId non-blank domain identifier, not an image path
     * @param speed positive finite pixels per tick
     * @param width positive finite hitbox width
     * @param height positive finite hitbox height
     * @throws NullPointerException if an identity is null
     * @throws IllegalArgumentException if an identifier is blank or settings are invalid
     */
    public ProjectileDefinition(Spell spell, String projectileTypeId,
                                double speed, double width, double height) {
        this(spell, projectileTypeId, speed, width, height, DEFAULT_DAMAGE, 0);
    }

    /**
     * Creates validated projectile settings, independent of visual dimensions.
     *
     * @param spell originating spell
     * @param projectileTypeId non-blank domain identifier, not an image path
     * @param speed positive finite pixels per tick
     * @param width positive finite hitbox width
     * @param height positive finite hitbox height
     * @param damage health removed from each enemy the hit reaches; must not be negative
     * @param blastSize side of the square around the impact that is also damaged, in pixels;
     *                  0 for a single-target hit; must be finite and not negative
     * @throws NullPointerException if an identity is null
     * @throws IllegalArgumentException if an identifier is blank or settings are invalid
     */
    public ProjectileDefinition(Spell spell, String projectileTypeId,
                                double speed, double width, double height,
                                int damage, double blastSize) {
        if (damage < 0 || !Double.isFinite(blastSize) || blastSize < 0) {
            throw new IllegalArgumentException(
                    "Damage and blast size must be finite and not negative");
        }
        this.spell = Objects.requireNonNull(spell);
        this.projectileTypeId = Objects.requireNonNull(projectileTypeId);
        if (projectileTypeId.isBlank() || !Double.isFinite(speed) || speed <= 0
                || !Double.isFinite(width) || width <= 0
                || !Double.isFinite(height) || height <= 0) {
            throw new IllegalArgumentException("Projectile settings must be positive and finite");
        }
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.damage = damage;
        this.blastSize = blastSize;
    }

    /**
     * Returns the originating spell.
     *
     * @return the originating spell shared by projectiles of this type
     */
    public Spell getSpell() {
        return spell;
    }

    /**
     * Returns the domain projectile type.
     *
     * @return the non-blank domain projectile type
     */
    public String getProjectileTypeId() {
        return projectileTypeId;
    }

    /**
     * Returns the configured speed in pixels per tick.
     *
     * @return the positive, finite speed in pixels per tick
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns the hitbox width.
     *
     * @return the positive, finite hitbox width in world pixels
     */
    public double getWidth() {
        return width;
    }

    /**
     * Returns the hitbox height.
     *
     * @return the positive, finite hitbox height in world pixels
     */
    public double getHeight() {
        return height;
    }

    /**
     * Returns the health removed from each enemy a hit reaches.
     *
     * @return the damage per enemy, not negative
     */
    public int getDamage() {
        return damage;
    }

    /**
     * Returns the side of the square around the impact that is also damaged.
     *
     * @return the blast size in world pixels; 0 when only the enemy hit is damaged
     */
    public double getBlastSize() {
        return blastSize;
    }
}
