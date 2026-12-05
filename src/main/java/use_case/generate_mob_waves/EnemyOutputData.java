package use_case.generate_mob_waves;

/**
 * Immutable copy of one enemy's values at the end of a tick.
 *
 * <p>It exists so that the live, mutable {@code Enemy} entities never leave the use-case layer.
 * Positions stay as {@code double}; rounding for display is the presenter's job.
 */
public class EnemyOutputData {
    private final double left;
    private final double top;
    private final double width;
    private final double height;
    private final boolean moving;
    private final boolean facingLeft;
    private final boolean defeated;
    private final int ticksSinceDefeat;
    private final int health;
    private final int maxHealth;
    private final String typeId;
    private final boolean attacking;
    private final int ticksIntoAttack;
    private final Status status;

    /**
     * Creates the output values of an enemy that has never been hurt.
     *
     * @param left left edge, in pixels
     * @param top top edge, in pixels
     * @param width hitbox width, in pixels
     * @param height hitbox height, in pixels
     * @param moving whether the enemy moved this tick
     * @param facingLeft whether the enemy's latest horizontal movement was to the left
     * @param defeated whether the enemy has been defeated and is fading out
     * @param ticksSinceDefeat ticks since the defeat, or 0 if not defeated
     * @param health current health, between 0 and {@code maxHealth}
     * @param maxHealth starting health, at least 1
     * @param typeId which kind of mob it is, such as {@code "slime"}
     * @param attacking whether it is in the middle of a timed attack
     * @param ticksIntoAttack ticks since that attack started, or 0
     */
    public EnemyOutputData(double left, double top, double width, double height,
                           boolean moving, boolean facingLeft, boolean defeated,
                           int ticksSinceDefeat, int health, int maxHealth, String typeId,
                           boolean attacking, int ticksIntoAttack) {
        this(left, top, width, height, moving, facingLeft, defeated, ticksSinceDefeat, health,
                maxHealth, typeId, attacking, ticksIntoAttack, Status.ordinary());
    }

    /**
     * Creates the enemy's output values.
     *
     * @param left left edge, in pixels
     * @param top top edge, in pixels
     * @param width hitbox width, in pixels
     * @param height hitbox height, in pixels
     * @param moving whether the enemy moved this tick
     * @param facingLeft whether the enemy's latest horizontal movement was to the left
     * @param defeated whether the enemy has been defeated and is fading out
     * @param ticksSinceDefeat ticks since the defeat, or 0 if not defeated
     * @param health current health, between 0 and {@code maxHealth}
     * @param maxHealth starting health, at least 1
     * @param typeId which kind of mob it is, such as {@code "slime"}
     * @param attacking whether it is in the middle of a timed attack
     * @param ticksIntoAttack ticks since that attack started, or 0
     * @param status when it was last hurt
     */
    public EnemyOutputData(double left, double top, double width, double height,
                           boolean moving, boolean facingLeft, boolean defeated,
                           int ticksSinceDefeat, int health, int maxHealth, String typeId,
                           boolean attacking, int ticksIntoAttack, Status status) {
        this.status = status;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.moving = moving;
        this.facingLeft = facingLeft;
        this.defeated = defeated;
        this.ticksSinceDefeat = ticksSinceDefeat;
        this.health = health;
        this.maxHealth = maxHealth;
        this.typeId = typeId;
        this.attacking = attacking;
        this.ticksIntoAttack = ticksIntoAttack;
    }

    /**
     * Returns the left edge.
     *
     * @return left edge, in pixels
     */
    public double getX() {
        return left;
    }

    /**
     * Returns the top edge.
     *
     * @return top edge, in pixels
     */
    public double getY() {
        return top;
    }

    /**
     * Returns the hitbox width.
     *
     * @return width, in pixels
     */
    public double getWidth() {
        return width;
    }

    /**
     * Returns the hitbox height.
     *
     * @return height, in pixels
     */
    public double getHeight() {
        return height;
    }

    /**
     * Returns whether the enemy moved this tick.
     *
     * @return {@code true} if it moved
     */
    public boolean isMoving() {
        return moving;
    }

    /**
     * Returns whether the enemy faces left.
     *
     * @return {@code true} if its latest horizontal movement was to the left
     */
    public boolean isFacingLeft() {
        return facingLeft;
    }

    /**
     * Returns whether the enemy has been defeated.
     *
     * @return {@code true} if it is defeated and fading out
     */
    public boolean isDefeated() {
        return defeated;
    }

    /**
     * Returns the ticks since the defeat.
     *
     * @return ticks since the defeat, or 0 if not defeated
     */
    public int getTicksSinceDefeat() {
        return ticksSinceDefeat;
    }

    /**
     * Returns the enemy's current health.
     *
     * @return between 0 and {@link #getMaxHealth()}
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the enemy's starting health.
     *
     * @return at least 1
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Returns which kind of mob this is.
     *
     * @return the type ID, such as {@code "slime"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns whether the enemy is in the middle of a timed attack (a swing or a shot).
     *
     * @return {@code true} while the attack lasts
     */
    public boolean isAttacking() {
        return attacking;
    }

    /**
     * Returns how far into its timed attack the enemy is.
     *
     * @return ticks since the attack started; 0 when not attacking
     */
    public int getTicksIntoAttack() {
        return ticksIntoAttack;
    }

    /**
     * Returns whether damage has ever hurt the enemy without defeating it.
     *
     * @return {@code true} once it has been hurt
     */
    public boolean hasBeenHurt() {
        return status.hurt;
    }

    /**
     * Returns how long ago the enemy was last hurt.
     *
     * @return ticks since that hurt; 0 if it has never been hurt
     */
    public int getTicksSinceHurt() {
        return status.ticksSinceHurt;
    }

    /** The values that change how the enemy is drawn: when it was last hurt. */
    public static final class Status {
        private final boolean hurt;
        private final int ticksSinceHurt;

        /**
         * Creates the status.
         *
         * @param hurt           whether damage has ever hurt it without defeating it
         * @param ticksSinceHurt ticks since the latest such damage; 0 if never hurt
         */
        public Status(boolean hurt, int ticksSinceHurt) {
            this.hurt = hurt;
            this.ticksSinceHurt = ticksSinceHurt;
        }

        /**
         * Returns the status of an enemy that has never been hurt.
         *
         * @return that status
         */
        public static Status ordinary() {
            return new Status(false, 0);
        }
    }
}
