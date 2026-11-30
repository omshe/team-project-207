package entity;

/**
 * A missile fired by a mob at the player, such as an arrow. It flies in a straight line at a
 * fixed velocity and carries the damage it deals when it reaches the player. It knows nothing
 * about the screen; the use case moves it, checks for hits and removes it.
 */
public final class EnemyProjectile {
    private double left;
    private double top;
    private final double width;
    private final double height;
    private final double velocityX;
    private final double velocityY;
    private final int damage;

    /**
     * Creates a projectile.
     *
     * @param left      starting left edge, in pixels
     * @param top       starting top edge, in pixels
     * @param width     hitbox width; positive
     * @param height    hitbox height; positive
     * @param velocityX horizontal movement per tick, in pixels
     * @param velocityY vertical movement per tick, in pixels
     * @param damage    damage dealt to the player on a hit; not negative
     * @throws IllegalArgumentException if a value is not finite, the size is not positive, or
     *     the damage is negative
     */
    public EnemyProjectile(double left, double top, double width, double height,
                           double velocityX, double velocityY, int damage) {
        if (!Double.isFinite(left) || !Double.isFinite(top) || !Double.isFinite(velocityX)
                || !Double.isFinite(velocityY) || !Double.isFinite(width)
                || !Double.isFinite(height) || width <= 0 || height <= 0 || damage < 0) {
            throw new IllegalArgumentException("Invalid enemy projectile");
        }
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.damage = damage;
    }

    /** Moves one tick along the projectile's fixed velocity. */
    public void move() {
        left = left + velocityX;
        top = top + velocityY;
    }

    /**
     * Returns the projectile's current hitbox.
     *
     * @return a new immutable hitbox at the current position
     */
    public Hitbox getHitbox() {
        return new Hitbox(left, top, width, height);
    }

    /**
     * Returns the horizontal velocity.
     *
     * @return pixels per tick
     */
    public double getVelocityX() {
        return velocityX;
    }

    /**
     * Returns the vertical velocity.
     *
     * @return pixels per tick
     */
    public double getVelocityY() {
        return velocityY;
    }

    /**
     * Returns the damage dealt to the player on a hit.
     *
     * @return not negative
     */
    public int getDamage() {
        return damage;
    }
}
