package use_case.generate_mob_waves;

/** Immutable settings for the missiles a ranged mob fires: damage, speed and hitbox size. */
public final class ArrowShot {
    private final int damage;
    private final double speed;
    private final double size;

    /**
     * Creates the settings.
     *
     * @param damage damage to the player on a hit; not negative
     * @param speed  pixels travelled per tick; positive and finite
     * @param size   side of the square hitbox, in pixels; positive and finite
     * @throws IllegalArgumentException if a value is out of range
     */
    public ArrowShot(int damage, double speed, double size) {
        if (damage < 0 || !Double.isFinite(speed) || speed <= 0 || !Double.isFinite(size)
                || size <= 0) {
            throw new IllegalArgumentException("Invalid arrow settings");
        }
        this.damage = damage;
        this.speed = speed;
        this.size = size;
    }

    /**
     * Returns the damage per hit.
     *
     * @return not negative
     */
    public int getDamage() {
        return damage;
    }

    /**
     * Returns the speed.
     *
     * @return pixels per tick
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns the side of the square hitbox.
     *
     * @return pixels
     */
    public double getSize() {
        return size;
    }
}
