package use_case.generate_mob_waves;

import entity.EnemyProjectile;

/**
 * Immutable values of one mob missile in flight, such as an arrow or a shockwave, for the
 * presenter.
 */
public class EnemyProjectileOutputData {
    private final String typeId;
    private final double left;
    private final double top;
    private final double width;
    private final double height;
    private final double velocityX;
    private final double velocityY;
    private final int ticksInFlight;

    /**
     * Creates the values of an arrow that has just been fired.
     *
     * @param left      left edge, in pixels
     * @param top       top edge, in pixels
     * @param width     hitbox width, in pixels
     * @param height    hitbox height, in pixels
     * @param velocityX horizontal movement per tick, in pixels
     * @param velocityY vertical movement per tick, in pixels
     */
    public EnemyProjectileOutputData(double left, double top, double width, double height,
                                     double velocityX, double velocityY) {
        this(EnemyProjectile.DEFAULT_TYPE_ID, left, top, width, height, velocityX, velocityY, 0);
    }

    /**
     * Creates the values.
     *
     * @param typeId        what kind of missile it is, such as {@code "shockwave"}
     * @param left          left edge, in pixels
     * @param top           top edge, in pixels
     * @param width         hitbox width, in pixels
     * @param height        hitbox height, in pixels
     * @param velocityX     horizontal movement per tick, in pixels
     * @param velocityY     vertical movement per tick, in pixels
     * @param ticksInFlight ticks since it was fired
     */
    public EnemyProjectileOutputData(String typeId, double left, double top, double width,
                                     double height, double velocityX, double velocityY,
                                     int ticksInFlight) {
        this.typeId = typeId;
        this.ticksInFlight = ticksInFlight;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    /**
     * Returns what kind of missile it is.
     *
     * @return the type ID, such as {@code "arrow"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns how long it has been flying, for animating it.
     *
     * @return ticks since it was fired
     */
    public int getTicksInFlight() {
        return ticksInFlight;
    }

    /**
     * Returns the horizontal centre.
     *
     * @return pixels
     */
    public double getCenterX() {
        return left + width / 2;
    }

    /**
     * Returns the vertical centre.
     *
     * @return pixels
     */
    public double getCenterY() {
        return top + height / 2;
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
}
