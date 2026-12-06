package use_case.generate_mob_waves;

import entity.EnemyProjectile;
import entity.Hitbox;
import java.util.Objects;

/**
 * Immutable description of a shockwave a mob sends along the ground: a square that starts at
 * the mob's centre and travels in a straight line toward where the player was when it was
 * launched. Walls and water stop it (it is ground-bound) and it fades out after its range, so
 * the player can dodge it by stepping sideways, by hiding behind a wall, or by being far
 * enough away.
 */
public final class GroundWave {
    private final String typeId;
    private final double size;
    private final double speed;
    private final double range;
    private final int damage;

    /**
     * Creates the description.
     *
     * @param typeId what kind of projectile it is, so the view can draw it; not blank
     * @param size   the side of its square hitbox, in pixels; finite and positive
     * @param speed  pixels travelled per tick; finite and positive
     * @param range  how far it travels before fading out, in pixels; finite and positive
     * @param damage damage when it reaches the player; not negative
     * @throws NullPointerException     if the type ID is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public GroundWave(String typeId, double size, double speed, double range, int damage) {
        this.typeId = Objects.requireNonNull(typeId);
        if (typeId.isBlank() || !isPositive(size) || !isPositive(speed) || !isPositive(range)
                || damage < 0) {
            throw new IllegalArgumentException("Invalid ground wave " + typeId);
        }
        this.size = size;
        this.speed = speed;
        this.range = range;
        this.damage = damage;
    }

    private static boolean isPositive(double value) {
        return Double.isFinite(value) && value > 0;
    }

    /**
     * Returns the wave's hitbox at launch: a square centred on the source's centre.
     *
     * @param source the mob sending it
     * @return the starting hitbox
     */
    public Hitbox startingBox(Hitbox source) {
        return new Hitbox(source.getCenterX() - size / 2, source.getCenterY() - size / 2, size,
                size);
    }

    /**
     * Returns whether a wave sent from the source now would reach the target: the target's
     * centre is within range, and the straight path to it is clear ground.
     *
     * @param source  the mob that would send it
     * @param target  the player's hitbox
     * @param context tells whether the ground is clear
     * @return {@code true} if the wave would get there
     */
    public boolean wouldReach(Hitbox source, Hitbox target, BossCombatContext context) {
        double distance = Math.hypot(target.getCenterX() - source.getCenterX(),
                target.getCenterY() - source.getCenterY());
        return distance <= range && context.hasGroundPath(startingBox(source), target);
    }

    /**
     * Creates the wave, heading from the source's centre toward the target's centre (or to
     * the right if they share a centre).
     *
     * @param source the mob sending it
     * @param target the player's hitbox
     * @return the projectile, ready to be fired
     */
    public EnemyProjectile launch(Hitbox source, Hitbox target) {
        double towardX = target.getCenterX() - source.getCenterX();
        double towardY = target.getCenterY() - source.getCenterY();
        double length = Math.hypot(towardX, towardY);
        double directionX = 1;
        double directionY = 0;
        if (length > 0) {
            directionX = towardX / length;
            directionY = towardY / length;
        }
        return new EnemyProjectile(typeId, startingBox(source), directionX * speed,
                directionY * speed, damage, range, true);
    }
}
