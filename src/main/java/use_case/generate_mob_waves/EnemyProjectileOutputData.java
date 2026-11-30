package use_case.generate_mob_waves;

/** Immutable values of one mob missile in flight, such as an arrow, for the presenter. */
public class EnemyProjectileOutputData {
    private final double left;
    private final double top;
    private final double width;
    private final double height;
    private final double velocityX;
    private final double velocityY;

    /**
     * Creates the values.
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
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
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
