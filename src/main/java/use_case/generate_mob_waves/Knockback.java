package use_case.generate_mob_waves;

/**
 * Immutable settings for how far a mob's hit pushes the player and for how long (the player
 * cannot steer while pushed).
 */
public final class Knockback {
    private final double distance;
    private final int ticks;

    /**
     * Creates knockback settings.
     *
     * @param distance how far a hit pushes the player, in pixels; finite and not negative
     * @param ticks    over how many ticks the push is spread; not negative
     * @throws IllegalArgumentException if a value is out of range
     */
    public Knockback(double distance, int ticks) {
        if (!Double.isFinite(distance) || distance < 0 || ticks < 0) {
            throw new IllegalArgumentException("Knockback must be finite and not negative");
        }
        this.distance = distance;
        this.ticks = ticks;
    }

    /**
     * Returns settings for hits that do not push the player.
     *
     * @return zero knockback
     */
    public static Knockback none() {
        return new Knockback(0, 0);
    }

    /**
     * Returns how far a hit pushes the player.
     *
     * @return the distance in pixels
     */
    public double getDistance() {
        return distance;
    }

    /**
     * Returns over how many ticks the push is spread.
     *
     * @return the duration in ticks
     */
    public int getTicks() {
        return ticks;
    }
}
