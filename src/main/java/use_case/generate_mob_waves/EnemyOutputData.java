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
     * Creates the output values of an enemy with no named attack, never hurt, not enraged and
     * not a boss.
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
     * @param status its attack name, hurt, enraged and boss values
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
     * Returns which of its attacks the enemy is playing.
     *
     * @return the attack's name, or an empty string when not attacking
     */
    public String getAttackId() {
        return status.attackId;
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

    /**
     * Returns whether the enemy is enraged.
     *
     * @return {@code true} in a boss's enraged phase
     */
    public boolean isEnraged() {
        return status.enraged;
    }

    /**
     * Returns whether the enemy is a boss.
     *
     * @return {@code true} for a boss, which the game shows with a boss health bar
     */
    public boolean isBoss() {
        return status.boss;
    }

    /**
     * Returns how high above the ground the enemy is, mid-jump.
     *
     * @return the height, in pixels; 0 on the ground
     */
    public double getLift() {
        return status.lift;
    }

    /**
     * Returns whether the enemy has marked where its next blow will land.
     *
     * @return {@code true} while a danger zone is marked
     */
    public boolean hasDangerZone() {
        return status.dangerZone != null;
    }

    /**
     * Returns where the enemy's next blow will land.
     *
     * @return the area, or {@code null} when none is marked (see {@link #hasDangerZone()})
     */
    public Area getDangerZone() {
        return status.dangerZone;
    }

    /** An immutable rectangle in world pixels: left and top edges, width and height. */
    public static final class Area {
        private final double left;
        private final double top;
        private final double width;
        private final double height;

        /**
         * Creates the rectangle.
         *
         * @param left   left edge, in pixels
         * @param top    top edge, in pixels
         * @param width  width, in pixels
         * @param height height, in pixels
         */
        public Area(double left, double top, double width, double height) {
            this.left = left;
            this.top = top;
            this.width = width;
            this.height = height;
        }

        /**
         * Returns the left edge.
         *
         * @return pixels
         */
        public double getLeft() {
            return left;
        }

        /**
         * Returns the top edge.
         *
         * @return pixels
         */
        public double getTop() {
            return top;
        }

        /**
         * Returns the width.
         *
         * @return pixels
         */
        public double getWidth() {
            return width;
        }

        /**
         * Returns the height.
         *
         * @return pixels
         */
        public double getHeight() {
            return height;
        }
    }

    /**
     * Immutable values about what an enemy is going through, beyond its position and health:
     * which attack it is playing, when it was last hurt, whether it is enraged, whether it
     * is a boss, how high it is mid-jump and where its next blow will land.
     */
    public static final class Status {
        private final String attackId;
        private final boolean hurt;
        private final int ticksSinceHurt;
        private final boolean enraged;
        private final boolean boss;
        private final double lift;
        private final Area dangerZone;

        /**
         * Creates the status.
         *
         * @param attackId       the attack being played, or an empty string for none
         * @param hurt           whether damage has ever hurt it without defeating it
         * @param ticksSinceHurt ticks since the latest such damage; 0 if never hurt
         * @param enraged        whether it is enraged
         * @param boss           whether it is a boss
         */
        public Status(String attackId, boolean hurt, int ticksSinceHurt, boolean enraged,
                      boolean boss) {
            this(attackId, hurt, ticksSinceHurt, enraged, boss, 0, null);
        }

        /**
         * Creates the status of an enemy that may be mid-jump or winding up a blow.
         *
         * @param attackId       the attack being played, or an empty string for none
         * @param hurt           whether damage has ever hurt it without defeating it
         * @param ticksSinceHurt ticks since the latest such damage; 0 if never hurt
         * @param enraged        whether it is enraged
         * @param boss           whether it is a boss
         * @param lift           how high above the ground it is, in pixels; 0 on the ground
         * @param dangerZone     where its next blow will land, or {@code null} if none is marked
         */
        public Status(String attackId, boolean hurt, int ticksSinceHurt, boolean enraged,
                      boolean boss, double lift, Area dangerZone) {
            this.attackId = attackId;
            this.hurt = hurt;
            this.ticksSinceHurt = ticksSinceHurt;
            this.enraged = enraged;
            this.boss = boss;
            this.lift = lift;
            this.dangerZone = dangerZone;
        }

        /**
         * Returns the status of an ordinary mob: no named attack, never hurt, calm, not a boss.
         *
         * @return that status
         */
        public static Status ordinary() {
            return new Status("", false, 0, false, false);
        }
    }
}
