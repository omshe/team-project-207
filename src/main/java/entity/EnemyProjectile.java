package entity;

/**
 * A missile fired by a mob at the player, such as an arrow or a boss's ground shockwave. It
 * flies in a straight line at a fixed velocity and carries the damage it deals when it reaches
 * the player. It may have a limited range, and may be <em>ground-bound</em> (it travels along
 * the ground, so walls and water stop it, where an arrow flies over them). It knows nothing
 * about the screen; the use case moves it, checks for hits and removes it.
 */
public final class EnemyProjectile {
    /** Type ID of projectiles created without one: the skeleton archer's arrow. */
    public static final String DEFAULT_TYPE_ID = "arrow";

    private final String typeId;
    private double left;
    private double top;
    private final double width;
    private final double height;
    private final double velocityX;
    private final double velocityY;
    private final int damage;
    private final double range;
    private final boolean groundBound;
    private double distanceTravelled;
    private int ticksInFlight;

    /**
     * Creates an arrow with no range limit that flies over walls.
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
        this(DEFAULT_TYPE_ID, new Hitbox(left, top, width, height), velocityX, velocityY,
                damage, Double.POSITIVE_INFINITY, false);
    }

    /**
     * Creates a projectile.
     *
     * @param typeId      what kind of projectile it is, such as {@code "shockwave"}; not blank
     * @param start       its hitbox at launch
     * @param velocityX   horizontal movement per tick, in pixels; finite
     * @param velocityY   vertical movement per tick, in pixels; finite
     * @param damage      damage dealt to the player on a hit; not negative
     * @param range       how far it may travel before it fades out, in pixels; positive (may be
     *                    infinite)
     * @param groundBound whether walls and water stop it
     * @throws NullPointerException     if the type ID or hitbox is null
     * @throws IllegalArgumentException if the type ID is blank, the hitbox or a velocity is not
     *     finite, the damage is negative or the range is not positive
     */
    public EnemyProjectile(String typeId, Hitbox start, double velocityX, double velocityY,
                           int damage, double range, boolean groundBound) {
        if (typeId == null || start == null) {
            throw new NullPointerException("Projectile type and start must not be null");
        }
        if (typeId.isBlank() || !isFiniteBox(start) || !Double.isFinite(velocityX)
                || !Double.isFinite(velocityY) || damage < 0 || Double.isNaN(range)
                || range <= 0) {
            throw new IllegalArgumentException("Invalid enemy projectile");
        }
        this.typeId = typeId;
        this.left = start.getX();
        this.top = start.getY();
        this.width = start.getWidth();
        this.height = start.getHeight();
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.damage = damage;
        this.range = range;
        this.groundBound = groundBound;
    }

    /** Whether every edge of the box is a finite number. */
    private static boolean isFiniteBox(Hitbox box) {
        return Double.isFinite(box.getX()) && Double.isFinite(box.getY())
                && Double.isFinite(box.getWidth()) && Double.isFinite(box.getHeight());
    }

    /** Moves one tick along the projectile's fixed velocity and counts the distance flown. */
    public void move() {
        left = left + velocityX;
        top = top + velocityY;
        distanceTravelled = distanceTravelled + Math.hypot(velocityX, velocityY);
        ticksInFlight = ticksInFlight + 1;
    }

    /**
     * Returns what kind of projectile this is.
     *
     * @return the type ID, such as {@code "arrow"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns how much of its next step it can still fly before its range runs out, as a share
     * of a whole step: it never reaches anything beyond that share of the step.
     *
     * @return 1 when a whole step fits in the range left (always, for an unlimited range or a
     *     projectile that does not move); otherwise from 0 up to, but not including, 1
     */
    public double getNextStepReach() {
        double stepLength = Math.hypot(velocityX, velocityY);
        double rangeLeft = Math.max(0, range - distanceTravelled);
        if (stepLength == 0 || rangeLeft >= stepLength) {
            return 1;
        }
        return rangeLeft / stepLength;
    }

    /**
     * Returns whether it has flown its whole range and should fade out.
     *
     * @return {@code true} once the distance travelled reaches the range
     */
    public boolean hasFlownFullRange() {
        return distanceTravelled >= range;
    }

    /**
     * Returns whether it travels along the ground, so walls and water stop it.
     *
     * @return {@code true} if ground-bound
     */
    public boolean isGroundBound() {
        return groundBound;
    }

    /**
     * Returns how many ticks it has flown, for animating it.
     *
     * @return the number of {@link #move()} calls so far
     */
    public int getTicksInFlight() {
        return ticksInFlight;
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
