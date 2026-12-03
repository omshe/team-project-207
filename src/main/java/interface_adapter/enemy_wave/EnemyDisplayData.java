package interface_adapter.enemy_wave;

/**
 * Immutable, display-ready values for drawing one enemy: a whole-pixel hitbox plus generic
 * movement, facing, defeat, health and hurt values. The view decides which sprite, animation
 * and health bar these mean.
 */
public class EnemyDisplayData {
    private final int left;
    private final int top;
    private final int width;
    private final int height;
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
     * Creates the display values of an enemy that has never been hurt.
     *
     * @param left left edge of the hitbox, in screen pixels
     * @param top top edge of the hitbox, in screen pixels
     * @param width hitbox width, in pixels
     * @param height hitbox height, in pixels
     * @param moving whether the enemy moved this tick
     * @param facingLeft whether the enemy faces left
     * @param defeated whether the enemy is defeated and should be drawn fading out
     * @param ticksSinceDefeat ticks since the defeat, or 0 if not defeated
     * @param health current health, between 0 and {@code maxHealth}
     * @param maxHealth starting health, at least 1
     * @param typeId which kind of mob it is, such as {@code "slime"}
     * @param attacking whether it is in the middle of a timed attack
     * @param ticksIntoAttack ticks since that attack started, or 0
     */
    public EnemyDisplayData(int left, int top, int width, int height, boolean moving,
                            boolean facingLeft, boolean defeated, int ticksSinceDefeat,
                            int health, int maxHealth, String typeId, boolean attacking,
                            int ticksIntoAttack) {
        this(left, top, width, height, moving, facingLeft, defeated, ticksSinceDefeat, health,
                maxHealth, typeId, attacking, ticksIntoAttack, Status.calm());
    }

    /**
     * Creates the display values.
     *
     * @param left left edge of the hitbox, in screen pixels
     * @param top top edge of the hitbox, in screen pixels
     * @param width hitbox width, in pixels
     * @param height hitbox height, in pixels
     * @param moving whether the enemy moved this tick
     * @param facingLeft whether the enemy faces left
     * @param defeated whether the enemy is defeated and should be drawn fading out
     * @param ticksSinceDefeat ticks since the defeat, or 0 if not defeated
     * @param health current health, between 0 and {@code maxHealth}
     * @param maxHealth starting health, at least 1
     * @param typeId which kind of mob it is, such as {@code "slime"}
     * @param attacking whether it is in the middle of a timed attack
     * @param ticksIntoAttack ticks since that attack started, or 0
     * @param status when it was last hurt
     */
    public EnemyDisplayData(int left, int top, int width, int height, boolean moving,
                            boolean facingLeft, boolean defeated, int ticksSinceDefeat,
                            int health, int maxHealth, String typeId, boolean attacking,
                            int ticksIntoAttack, Status status) {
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
     * Returns the left edge of the hitbox.
     *
     * @return left edge, in screen pixels
     */
    public int getX() {
        return left;
    }

    /**
     * Returns the top edge of the hitbox.
     *
     * @return top edge, in screen pixels
     */
    public int getY() {
        return top;
    }

    /**
     * Returns the hitbox width.
     *
     * @return width, in pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the hitbox height.
     *
     * @return height, in pixels
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns whether the enemy moved this tick.
     *
     * @return {@code true} if it moved (draw walking), {@code false} if still (draw idle)
     */
    public boolean isMoving() {
        return moving;
    }

    /**
     * Returns whether the enemy faces left.
     *
     * @return {@code true} if facing left
     */
    public boolean isFacingLeft() {
        return facingLeft;
    }

    /**
     * Returns whether the enemy is defeated.
     *
     * @return {@code true} if it should be drawn fading out (it has no hitbox any more)
     */
    public boolean isDefeated() {
        return defeated;
    }

    /**
     * Returns the ticks since the defeat, used to pick the death-animation frame.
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
     * Returns whether the enemy has ever been hurt without being defeated.
     *
     * @return {@code true} once it has been hurt
     */
    public boolean hasBeenHurt() {
        return status.hurt;
    }

    /**
     * Returns how long ago the enemy was last hurt, so the view can play its flinch once.
     *
     * @return ticks since that hurt; 0 if it has never been hurt
     */
    public int getTicksSinceHurt() {
        return status.ticksSinceHurt;
    }

    /** The values that change how the enemy is animated: when it was last hurt. */
    public static final class Status {
        private final boolean hurt;
        private final int ticksSinceHurt;

        /**
         * Creates the values.
         *
         * @param hurt           whether it has ever been hurt without being defeated
         * @param ticksSinceHurt ticks since it was last hurt; 0 if never
         */
        public Status(boolean hurt, int ticksSinceHurt) {
            this.hurt = hurt;
            this.ticksSinceHurt = ticksSinceHurt;
        }

        /**
         * Returns the values of an enemy that has never been hurt.
         *
         * @return those values
         */
        public static Status calm() {
            return new Status(false, 0);
        }
    }
}
