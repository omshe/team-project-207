package use_case.cast_spell;

/** Immutable collision geometry; deliberately has no enemy or storage references. */
public final class ProjectileImpactContext {
    private final double centerX;
    private final double centerY;
    private final double velocityX;
    private final double velocityY;

    /**
     * Captures a collision and the projectile's incoming fixed velocity.
     *
     * @param centerX finite collision centre X
     * @param centerY finite collision centre Y
     * @param velocityX finite horizontal incoming velocity
     * @param velocityY finite vertical incoming velocity
     * @throws IllegalArgumentException if a centre coordinate or velocity is not finite
     */
    public ProjectileImpactContext(double centerX, double centerY,
                                   double velocityX, double velocityY) {
        if (!Double.isFinite(centerX) || !Double.isFinite(centerY)
                || !Double.isFinite(velocityX) || !Double.isFinite(velocityY)) {
            throw new IllegalArgumentException("Contact geometry must be finite");
        }
        this.centerX = centerX;
        this.centerY = centerY;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    /**
     * Returns the collision centre X.
     *
     * @return the finite horizontal collision centre in world pixels
     */
    public double getCenterX() {
        return centerX;
    }

    /**
     * Returns the collision centre Y.
     *
     * @return the finite vertical collision centre in world pixels
     */
    public double getCenterY() {
        return centerY;
    }

    /**
     * Returns the fixed incoming horizontal velocity.
     *
     * @return the fixed horizontal incoming displacement in pixels per tick
     */
    public double getVelocityX() {
        return velocityX;
    }

    /**
     * Returns the fixed incoming vertical velocity.
     *
     * @return the fixed vertical incoming displacement in pixels per tick
     */
    public double getVelocityY() {
        return velocityY;
    }
}
