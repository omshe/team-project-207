package entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A basic enemy (mob) that chases a target, stops when it reaches it, and can be defeated.
 *
 * <p>An enemy has a position (top-left corner of its hitbox, in pixels), a fixed hitbox size
 * and a speed in <b>pixels per tick</b>. It knows nothing about sprites, the screen or input;
 * it only records whether it moved on its last tick and which horizontal way it last moved, so
 * outer layers can choose an animation.
 *
 * <p><b>Pursuit contract</b> ({@link #pursue(Hitbox, MovementSpace)}): each call moves the
 * enemy at most {@code speed} pixels toward the target's centre. The step length is the same
 * in every direction, so diagonal chasing is not faster. The enemy never moves past the point
 * where its hitbox first touches the target (see {@link Hitbox#touches(Hitbox)}), so it cannot
 * overshoot even when the remaining gap is smaller than one step. While touching, it stays
 * still; once the target moves away, the next call resumes the chase.
 *
 * <p><b>Going around obstacles (wall following).</b> Every step must be allowed by the given
 * {@link MovementSpace}. If the straight step is not allowed, the enemy starts <em>following
 * the obstacle</em>, like walking along a wall with one hand on it:
 * <ol>
 *   <li>Before that, a blocked step is not wasted: the enemy moves as far along it as is
 *       allowed, so it ends up flush against the obstacle. Being flush is what lets it tell
 *       a real corner (the wall has ended) from a small gap.</li>
 *   <li>It picks a walking direction along one world axis, perpendicular to its main heading
 *       and on the side of the target where possible, and remembers on which side the
 *       obstacle (the "wall") is. Obstacles (tiles and hitboxes) are axis-aligned, so walking
 *       along the axes slides cleanly along their edges.</li>
 *   <li>While following, it turns toward the wall when the wall ends (going round an outside
 *       corner), keeps walking while the wall continues, and turns away from the wall when
 *       something blocks the way ahead (an inside corner). The wall only counts as ended when
 *       there is room for two whole steps toward it; a smaller gap is closed instead. Without
 *       that margin, a gap left over from the last step looks like a corner and the enemy
 *       turns in circles.</li>
 *   <li>It stops following and heads straight for the target again only when the straight
 *       step is free <em>and</em> either it is now closer to the target than when it got
 *       blocked, or the target is no longer on the wall's side. This rule is what stops it
 *       from stepping back into the same corner over and over.</li>
 * </ol>
 * If it cannot move in any of these ways, it stops following and waits this tick. This is a
 * simple local rule, not full pathfinding: routes can be longer than the shortest one, an
 * enemy may circle an obstacle when the target is unreachable, and a dead end can still trap
 * it. For real routes, the use case plans the way tile by tile and steps the enemy along it
 * with {@link #moveToward(double, double, MovementSpace)}.
 *
 * <p><b>Health and defeat.</b> An enemy starts with its maximum health. {@link #takeDamage(int)}
 * lowers it, never below 0, and defeats the enemy when it reaches 0. {@link #defeat()} is
 * one-way. A defeated enemy never moves, takes damage or attacks again, and only counts the
 * ticks since its defeat, so the use case can decide when to remove it (for example, after a
 * death animation).
 *
 * <p><b>Attack cooldown.</b> After an attack, an enemy must wait a number of ticks before it can
 * attack again ({@link #startAttackCooldown(int)}, {@link #advanceAttackCooldown()}). A new
 * enemy can attack straight away. What an attack does is decided by the use case.
 *
 * <p><b>Attack swing.</b> Some attacks take time: {@link #startAttack(int, int)} starts a swing
 * that strikes a given number of ticks in and lasts a given number of ticks in total (wind-up,
 * strike, recovery). {@link #advanceAttack()} counts one tick and reports the strike tick, so
 * the use case can decide then whether the strike lands. While the swing lasts the enemy is
 * {@linkplain #isAttacking() attacking}; defeat cancels it.
 *
 * <p><b>Named attacks and cooldowns.</b> A mob with several attacks names each swing
 * ({@link #startAttack(String, int, int)}), so the view can show the right animation and the
 * use case can tell which attack is in progress. It may also keep separate named cooldowns
 * ({@link #startCooldown(String, int)}) besides its main attack cooldown; every cooldown counts
 * down together in {@link #advanceAttackCooldown()}.
 *
 * <p><b>Hurt.</b> Damage that leaves the enemy alive marks it as hurt and restarts a hurt
 * timer, counted by {@link #advanceHurtTimer()}, so outer layers can show it flinch.
 *
 * <p><b>Enraged.</b> {@link #enrage(double)} is one-way, like defeat: it multiplies the enemy's
 * speed once and marks it as enraged for the rest of its life.
 *
 * <p><b>Aim, danger zone and lift.</b> A move can lock its aim on a point
 * ({@link #aimAt(double, double)}) so a blow lands where the player <em>was</em>, mark the area
 * its next blow will hit ({@link #markDangerZone(Hitbox)}) so the player can see it coming,
 * and lift the enemy off the ground for a jump ({@link #setLift(double)}), moving it through the
 * air with {@link #flyToward(double, double, double)}. Starting or finishing an attack, and
 * defeat, clear the danger zone and put the enemy back on the ground.
 *
 * <p><b>Player contact.</b> The use case can record whether the enemy's body touched the player
 * on its latest turn ({@link #setTouchingPlayer(boolean)}), so a solid mob can react once when
 * a contact begins rather than on every tick it lasts. A new enemy is not touching the player.
 *
 * <p><b>Type.</b> Each enemy carries a type ID (for example {@code "slime"}) naming which kind
 * of mob it is, so the use case can look up its behaviour and the view its artwork.
 */
public class Enemy {
    /** Type ID of enemies created without one: the basic slime. */
    public static final String DEFAULT_TYPE_ID = "slime";
    /** Attack ID of swings started without one: the kind's only attack. */
    public static final String DEFAULT_ATTACK_ID = "attack";

    /** Halvings used to find the longest allowed part of a blocked step. */
    private static final int STEP_SEARCH_ROUNDS = 12;
    /** Shorter partial steps than this, in pixels, count as not moving. */
    private static final double MIN_PARTIAL_STEP = 1e-3;

    private double left;
    private double top;
    private final double width;
    private final double height;
    private double speed;
    private boolean moving;
    private boolean facingLeft;
    /** Which way to start following when the target gives no hint: +1 or -1 along the axis. */
    private int preferredSide = 1;
    /** Whether the enemy is currently following an obstacle's edge. */
    private boolean followingObstacle;
    /** The world-axis direction (-1, 0 or 1 on each axis) it walks while following. */
    private int walkX;
    private int walkY;
    /** The world-axis direction (-1, 0 or 1 on each axis) of the obstacle while following. */
    private int wallX;
    private int wallY;
    /** Distance to the target's centre when it started following. */
    private double distanceWhenBlocked;
    private boolean defeated;
    private int ticksSinceDefeat;
    private final int maxHealth;
    private int health;
    /** Ticks left before this enemy may attack again; 0 means it is ready. */
    private int attackCooldownTicks;
    private final String typeId;
    private boolean attacking;
    private int attackTick;
    private int attackStrikeTick;
    private int attackDurationTicks;
    private String attackId = "";
    /** Ticks left on each named cooldown; a name that is absent was never started. */
    private final Map<String, Integer> namedCooldownTicks = new HashMap<>();
    private boolean hurt;
    private int ticksSinceHurt;
    private boolean enraged;
    /** The point the current move is aimed at, and the unit direction to it when aimed. */
    private double aimX;
    private double aimY;
    private double aimDirectionX = 1;
    private double aimDirectionY;
    /** Height above the ground mid-jump, in pixels; 0 on the ground. */
    private double lift;
    /** Where the blow being wound up will land; {@code null} when none is marked. */
    private Hitbox dangerZone;
    /** Where a leaping enemy will land; other enemies keep their distance from it. */
    private Hitbox reservedSpot;
    /** Whether its body touched the player on its latest turn, as the use case recorded. */
    private boolean touchingPlayer;

    /**
     * Creates an enemy with 1 health that starts still and facing right.
     *
     * @param left starting left edge, in pixels
     * @param top starting top edge, in pixels
     * @param width hitbox width, in pixels; must be positive
     * @param height hitbox height, in pixels; must be positive
     * @param speed largest distance moved per tick, in pixels; must not be negative
     * @throws IllegalArgumentException if the size is not positive or the speed is negative
     */
    public Enemy(double left, double top, double width, double height, double speed) {
        this(left, top, width, height, speed, 1);
    }

    /**
     * Creates an enemy at full health that starts still and facing right.
     *
     * @param left starting left edge, in pixels
     * @param top starting top edge, in pixels
     * @param width hitbox width, in pixels; must be positive
     * @param height hitbox height, in pixels; must be positive
     * @param speed largest distance moved per tick, in pixels; must not be negative
     * @param maxHealth starting and largest health; must be at least 1
     * @throws IllegalArgumentException if the size is not positive, the speed is negative or
     *     the health is below 1
     */
    public Enemy(double left, double top, double width, double height, double speed,
                 int maxHealth) {
        this(DEFAULT_TYPE_ID, left, top, width, height, speed, maxHealth);
    }

    /**
     * Creates an enemy of a given type at full health that starts still and facing right.
     *
     * @param typeId which kind of mob this is, such as {@code "slime"}; must not be blank
     * @param left starting left edge, in pixels
     * @param top starting top edge, in pixels
     * @param width hitbox width, in pixels; must be positive
     * @param height hitbox height, in pixels; must be positive
     * @param speed largest distance moved per tick, in pixels; must not be negative
     * @param maxHealth starting and largest health; must be at least 1
     * @throws IllegalArgumentException if the type ID is null or blank, the size is not
     *     positive, the speed is negative or the health is below 1
     */
    public Enemy(String typeId, double left, double top, double width, double height,
                 double speed, int maxHealth) {
        if (typeId == null || typeId.isBlank()) {
            throw new IllegalArgumentException("Enemy type ID must not be blank");
        }
        if (maxHealth < 1) {
            throw new IllegalArgumentException("Enemy health must be at least 1, got "
                    + maxHealth);
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Enemy size must be positive, got " + width + " x " + height);
        }
        if (speed < 0) {
            throw new IllegalArgumentException("Enemy speed must not be negative, got " + speed);
        }
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.typeId = typeId;
    }

    /**
     * Moves one tick toward the target with nothing in the way.
     *
     * <p>Same as {@link #pursue(Hitbox, MovementSpace)} with a space that allows every step.
     *
     * @param target the hitbox to chase, normally the player's, at its position for this tick
     */
    public void pursue(Hitbox target) {
        pursue(target, (current, next) -> true);
    }

    /**
     * Moves one tick toward the target, going around anything the space forbids (see the class
     * contract). A defeated enemy does not move.
     *
     * <p>Afterwards {@link #isMoving()} reports whether the enemy actually moved this tick, and
     * {@link #isFacingLeft()} reports the horizontal direction of its latest movement.
     *
     * @param target the hitbox to chase, normally the player's, at its position for this tick
     * @param space  decides which steps are allowed
     */
    public void pursue(Hitbox target, MovementSpace space) {
        moving = false;
        if (defeated) {
            return;
        }
        Hitbox current = getHitbox();
        double deltaX = target.getCenterX() - current.getCenterX();
        double deltaY = target.getCenterY() - current.getCenterY();
        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY);

        // Already in contact: stay put. Zero distance (coincident centres) is checked
        // explicitly so the division below can never divide by zero.
        if (distance == 0 || current.touches(target)) {
            return;
        }

        // Unit vector from this enemy's centre to the target's centre.
        double directionX = deltaX / distance;
        double directionY = deltaY / distance;

        // 1. The straight step, shortened so it stops exactly at first contact.
        double straightStep = Math.min(speed, distanceUntilContact(current, target,
                directionX, directionY));
        if (straightStep <= 0) {
            return;
        }

        // 2. Already going round an obstacle: keep following it until it is safe to leave.
        if (followingObstacle) {
            followObstacle(current, directionX, directionY, straightStep, distance, target,
                    space);
            return;
        }

        // 3. Free to go straight (a full step means the way is clear).
        if (tryStep(current, directionX, directionY, straightStep, target, space)) {
            return;
        }

        // A blocked straight step first closes the gap to whatever is in the way.
        if (tryPartialStep(current, directionX, directionY, straightStep, target, space)) {
            return;
        }

        // 4. Blocked: start walking around whatever is in the way.
        startFollowing(current, directionX, directionY, distance, target, space);
    }

    /**
     * Starts following an obstacle: walks perpendicular to the main heading, preferring the
     * side the target is on, and remembers that the obstacle lies in the main heading's
     * direction. If neither side is free, it tries moving along the main heading's axis alone,
     * without starting to follow.
     */
    private void startFollowing(Hitbox current, double directionX, double directionY,
                                double distance, Hitbox target, MovementSpace space) {
        boolean headingSideways = Math.abs(directionX) >= Math.abs(directionY);
        int headingX = 0;
        int headingY = 0;
        double minorComponent;
        if (headingSideways) {
            headingX = (int) Math.signum(directionX);
            minorComponent = directionY;
        } else {
            headingY = (int) Math.signum(directionY);
            minorComponent = directionX;
        }

        // Go round on the side the target is on; with no hint, use the remembered side.
        int firstSide = preferredSide;
        if (minorComponent > 0) {
            firstSide = 1;
        } else if (minorComponent < 0) {
            firstSide = -1;
        }

        int[] sides = {firstSide, -firstSide};
        for (int side : sides) {
            // The walking direction is perpendicular to the heading: swap the axes.
            int stepX = Math.abs(headingY) * side;
            int stepY = Math.abs(headingX) * side;
            if (tryStep(current, stepX, stepY, speed, target, space)) {
                preferredSide = side;
                followingObstacle = true;
                walkX = stepX;
                walkY = stepY;
                wallX = headingX;
                wallY = headingY;
                distanceWhenBlocked = distance;
                return;
            }
        }

        // Nothing sideways: try the main heading's axis on its own (a partial straight step).
        double headingComponent = Math.abs(directionX) * Math.abs(headingX)
                + Math.abs(directionY) * Math.abs(headingY);
        tryStep(current, headingX, headingY, speed * headingComponent, target, space);
    }

    /**
     * One tick of following an obstacle's edge (see the class contract for the rules).
     */
    private void followObstacle(Hitbox current, double directionX, double directionY,
                                double straightStep, double distance, Hitbox target,
                                MovementSpace space) {
        // Leave only when going straight cannot lead straight back into the same corner.
        boolean closerThanWhenBlocked =
                distance < distanceWhenBlocked - Hitbox.CONTACT_TOLERANCE;
        boolean targetAwayFromWall = directionX * wallX + directionY * wallY <= 0;
        if ((closerThanWhenBlocked || targetAwayFromWall)
                && tryStep(current, directionX, directionY, straightStep, target, space)) {
            followingObstacle = false;
            return;
        }

        // Outside corner: the wall has really ended (there is room for two whole steps toward
        // it, more than any leftover gap), so turn toward where it was.
        if (canStep(current, wallX, wallY, 2 * speed, target, space)
                && tryStep(current, wallX, wallY, speed, target, space)) {
            final int oldWalkX = walkX;
            final int oldWalkY = walkY;
            walkX = wallX;
            walkY = wallY;
            wallX = -oldWalkX;
            wallY = -oldWalkY;
            return;
        }

        // A small gap to the wall: close it first so the corner check above stays reliable.
        if (tryPartialStep(current, wallX, wallY, speed, target, space)) {
            return;
        }

        // The wall continues: keep walking along it, up to anything ahead.
        if (tryStep(current, walkX, walkY, speed, target, space)
                || tryPartialStep(current, walkX, walkY, speed, target, space)) {
            return;
        }

        // Inside corner: something blocks the way ahead, so turn away from the wall.
        if (tryStep(current, -wallX, -wallY, speed, target, space)
                || tryPartialStep(current, -wallX, -wallY, speed, target, space)) {
            final int oldWalkX = walkX;
            final int oldWalkY = walkY;
            walkX = -wallX;
            walkY = -wallY;
            wallX = oldWalkX;
            wallY = oldWalkY;
            return;
        }

        // Boxed in: give up following; the next tick starts afresh.
        followingObstacle = false;
    }

    /**
     * Returns whether a step would be allowed, without moving.
     */
    private boolean canStep(Hitbox current, double directionX, double directionY,
                            double length, Hitbox target, MovementSpace space) {
        Hitbox next = new Hitbox(left + directionX * length, top + directionY * length,
                width, height);
        return !next.overlaps(target) && space.canOccupy(current, next);
    }

    /**
     * Moves the longest allowed part of a blocked step, found by repeatedly halving the
     * interval between "allowed" and "blocked". This brings the enemy flush against an
     * obstacle instead of stopping up to a whole step short of it.
     *
     * @return {@code true} if the enemy moved at least {@link #MIN_PARTIAL_STEP}
     */
    private boolean tryPartialStep(Hitbox current, double directionX, double directionY,
                                   double length, Hitbox target, MovementSpace space) {
        double allowed = 0;
        double blocked = length;
        for (int round = 0; round < STEP_SEARCH_ROUNDS; round++) {
            double middle = (allowed + blocked) / 2;
            if (canStep(current, directionX, directionY, middle, target, space)) {
                allowed = middle;
            } else {
                blocked = middle;
            }
        }
        if (allowed < MIN_PARTIAL_STEP) {
            return false;
        }
        return tryStep(current, directionX, directionY, allowed, target, space);
    }

    /**
     * Moves by {@code length} along the given unit direction if that step neither overlaps the
     * target nor is forbidden by the space. Callers always pass a non-zero direction and a
     * positive length.
     *
     * @return {@code true} if the enemy moved
     */
    private boolean tryStep(Hitbox current, double directionX, double directionY,
                            double length, Hitbox target, MovementSpace space) {
        Hitbox next = new Hitbox(left + directionX * length, top + directionY * length,
                width, height);
        if (next.overlaps(target) || !space.canOccupy(current, next)) {
            return false;
        }
        left = next.getX();
        top = next.getY();
        moving = true;
        updateFacing(directionX);
        return true;
    }

    /**
     * Returns how far this enemy can travel along the direction before first touching the
     * target.
     *
     * <p>Moving toward the target's centre shrinks the gap on each axis at a constant rate
     * (the absolute value of that axis' direction component). The boxes touch once
     * <em>both</em> gaps reach zero, so contact happens at the later of the two per-axis times.
     * An axis whose gap is already closed contributes zero.
     */
    private static double distanceUntilContact(Hitbox current, Hitbox target,
                                               double directionX, double directionY) {
        double gapX = current.horizontalGapTo(target);
        double gapY = current.verticalGapTo(target);

        double distanceToCloseX = 0;
        if (gapX > 0) {
            // A positive gap means the centres differ on this axis, so directionX is not zero.
            distanceToCloseX = gapX / Math.abs(directionX);
        }
        double distanceToCloseY = 0;
        if (gapY > 0) {
            distanceToCloseY = gapY / Math.abs(directionY);
        }
        return Math.max(distanceToCloseX, distanceToCloseY);
    }

    /** Remembers the horizontal direction of the latest movement; purely vertical moves keep it. */
    private void updateFacing(double directionX) {
        if (directionX < 0) {
            facingLeft = true;
        } else if (directionX > 0) {
            facingLeft = false;
        }
    }

    /**
     * Defeats this enemy. It stops moving at once and never moves again. Calling this again
     * has no further effect, so the defeat timer is not restarted.
     */
    public void defeat() {
        if (defeated) {
            return;
        }
        defeated = true;
        moving = false;
        attacking = false;
        followingObstacle = false;
        ticksSinceDefeat = 0;
        landAndClearDanger();
    }

    /** Puts the enemy back on the ground and clears its danger zone. */
    private void landAndClearDanger() {
        lift = 0;
        dangerZone = null;
        reservedSpot = null;
    }

    /**
     * Returns whether this enemy has been defeated.
     *
     * @return {@code true} once {@link #defeat()} has been called
     */
    public boolean isDefeated() {
        return defeated;
    }

    /**
     * Lowers this enemy's health by the given amount, never below 0. When it reaches 0, the
     * enemy is defeated (see {@link #defeat()}). A defeated enemy ignores further damage.
     *
     * @param amount how much health to remove; must not be negative
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Damage must not be negative, got " + amount);
        }
        if (defeated) {
            return;
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            defeat();
            return;
        }
        if (amount > 0) {
            hurt = true;
            ticksSinceHurt = 0;
        }
    }

    /**
     * Returns whether damage has ever hurt this enemy without defeating it.
     *
     * @return {@code true} once a {@link #takeDamage(int)} call of more than 0 left it alive
     */
    public boolean hasBeenHurt() {
        return hurt;
    }

    /**
     * Returns how many ticks have been counted since the latest damage that left it alive.
     *
     * @return 0 right after that damage (or if it has never been hurt), then 1, 2, ... per
     *     {@link #advanceHurtTimer()} call
     */
    public int getTicksSinceHurt() {
        return ticksSinceHurt;
    }

    /** Counts one more tick since the latest hurt. Does nothing if it has never been hurt. */
    public void advanceHurtTimer() {
        if (hurt) {
            ticksSinceHurt = ticksSinceHurt + 1;
        }
    }

    /**
     * Enrages this enemy: its speed is multiplied once, for the rest of its life. Calling this
     * again, or on a defeated enemy, has no effect.
     *
     * @param speedMultiplier how many times faster it becomes; finite and at least 1
     * @throws IllegalArgumentException if the multiplier is not finite or is below 1
     */
    public void enrage(double speedMultiplier) {
        if (!Double.isFinite(speedMultiplier) || speedMultiplier < 1) {
            throw new IllegalArgumentException("Enraging must not slow an enemy down, got "
                    + speedMultiplier);
        }
        if (enraged || defeated) {
            return;
        }
        enraged = true;
        speed = speed * speedMultiplier;
    }

    /**
     * Returns whether this enemy is enraged.
     *
     * @return {@code true} once {@link #enrage(double)} has taken effect
     */
    public boolean isEnraged() {
        return enraged;
    }

    /**
     * Returns this enemy's current health.
     *
     * @return between 0 and {@link #getMaxHealth()}; 0 once defeated by damage
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the health this enemy started with.
     *
     * @return the largest health this enemy can have, at least 1
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Returns whether this enemy may attack now.
     *
     * @return {@code true} if it is not defeated and its attack cooldown has run out
     */
    public boolean isReadyToAttack() {
        return !defeated && attackCooldownTicks == 0;
    }

    /**
     * Makes this enemy wait before its next attack. Call it right after it attacks.
     *
     * @param ticks how many calls to {@link #advanceAttackCooldown()} must pass before it is
     *     ready again; must not be negative
     * @throws IllegalArgumentException if {@code ticks} is negative
     */
    public void startAttackCooldown(int ticks) {
        if (ticks < 0) {
            throw new IllegalArgumentException("Cooldown must not be negative, got " + ticks);
        }
        attackCooldownTicks = ticks;
    }

    /**
     * Counts one tick of the attack cooldown and of every named cooldown. A cooldown that has
     * already run out stays at 0.
     */
    public void advanceAttackCooldown() {
        if (attackCooldownTicks > 0) {
            attackCooldownTicks = attackCooldownTicks - 1;
        }
        for (Map.Entry<String, Integer> cooldown : namedCooldownTicks.entrySet()) {
            if (cooldown.getValue() > 0) {
                cooldown.setValue(cooldown.getValue() - 1);
            }
        }
    }

    /**
     * Starts (or restarts) a named cooldown, separate from the main attack cooldown, for a mob
     * with an attack that has its own wait.
     *
     * @param name  which cooldown, such as {@code "slam"}; not blank
     * @param ticks how many calls to {@link #advanceAttackCooldown()} must pass before it is
     *     over; must not be negative
     * @throws IllegalArgumentException if the name is null or blank, or the ticks are negative
     */
    public void startCooldown(String name, int ticks) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A cooldown needs a name");
        }
        if (ticks < 0) {
            throw new IllegalArgumentException("Cooldown must not be negative, got " + ticks);
        }
        namedCooldownTicks.put(name, ticks);
    }

    /**
     * Returns whether a named cooldown has ever been started on this enemy.
     *
     * @param name which cooldown
     * @return {@code true} once {@link #startCooldown(String, int)} has been called with it
     */
    public boolean hasStartedCooldown(String name) {
        return namedCooldownTicks.containsKey(name);
    }

    /**
     * Returns whether a named cooldown is over.
     *
     * @param name which cooldown
     * @return {@code true} if it has run out or was never started
     */
    public boolean isCooldownOver(String name) {
        return namedCooldownTicks.getOrDefault(name, 0) == 0;
    }

    /**
     * Starts a timed attack swing named {@link #DEFAULT_ATTACK_ID}, for a mob with one attack.
     * Same as {@link #startAttack(String, int, int)} with that name.
     *
     * @param strikeTicks   on which tick of the swing the blow lands; must be at least 1
     * @param durationTicks how long the whole swing lasts; must be at least {@code strikeTicks}
     * @throws IllegalArgumentException if the tick counts are out of range
     */
    public void startAttack(int strikeTicks, int durationTicks) {
        startAttack(DEFAULT_ATTACK_ID, strikeTicks, durationTicks);
    }

    /**
     * Starts a named, timed attack swing. The enemy stops moving for this tick. Does nothing if
     * it is defeated or already swinging.
     *
     * @param name          which of the mob's attacks this is, such as {@code "slam"}; not
     *                      blank
     * @param strikeTicks   on which tick of the swing the blow lands; must be at least 1
     * @param durationTicks how long the whole swing lasts; must be at least {@code strikeTicks}
     * @throws IllegalArgumentException if the name is null or blank, or the tick counts are out
     *     of range
     */
    public void startAttack(String name, int strikeTicks, int durationTicks) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("An attack needs a name");
        }
        if (strikeTicks < 1 || durationTicks < strikeTicks) {
            throw new IllegalArgumentException("Attack must strike within its duration");
        }
        if (defeated || attacking) {
            return;
        }
        attackId = name;
        attacking = true;
        attackTick = 0;
        attackStrikeTick = strikeTicks;
        attackDurationTicks = durationTicks;
        moving = false;
        landAndClearDanger();
    }

    /**
     * Counts one tick of the current swing.
     *
     * @return {@code true} exactly on the tick the blow lands; {@code false} otherwise,
     *     including when the enemy is not swinging
     */
    public boolean advanceAttack() {
        if (!attacking) {
            return false;
        }
        attackTick = attackTick + 1;
        boolean strikes = attackTick == attackStrikeTick;
        if (attackTick >= attackDurationTicks) {
            attacking = false;
            landAndClearDanger();
        }
        return strikes;
    }

    /**
     * Returns whether a timed swing is in progress.
     *
     * @return {@code true} from {@link #startAttack(int, int)} until the swing's last tick
     */
    public boolean isAttacking() {
        return attacking;
    }

    /**
     * Returns which attack is in progress.
     *
     * @return the current swing's name, or an empty string when not swinging
     */
    public String getAttackId() {
        if (!attacking) {
            return "";
        }
        return attackId;
    }

    /**
     * Returns how far into the current swing the enemy is, so the view can pick a frame.
     *
     * @return ticks counted since the swing started; 0 on its first tick or when not swinging
     */
    public int getTicksIntoAttack() {
        if (!attacking) {
            return 0;
        }
        return attackTick;
    }

    /**
     * Moves one tick straight away from a threat, for a mob that wants to keep its distance.
     * If the straight step is not allowed, it tries the horizontal part alone and then the
     * vertical part alone; if none is allowed it stays put. A defeated enemy does not move.
     * Retreating ends any obstacle following started by {@link #pursue(Hitbox, MovementSpace)}.
     *
     * @param threat the hitbox to move away from, normally the player's
     * @param space  decides which steps are allowed
     */
    public void retreatFrom(Hitbox threat, MovementSpace space) {
        moving = false;
        if (defeated) {
            return;
        }
        followingObstacle = false;
        Hitbox current = getHitbox();
        double awayX = current.getCenterX() - threat.getCenterX();
        double awayY = current.getCenterY() - threat.getCenterY();
        double distance = Math.hypot(awayX, awayY);
        if (distance == 0) {
            // Exactly on top of the threat: back off the way it is not facing.
            awayX = -1;
            if (facingLeft) {
                awayX = 1;
            }
            awayY = 0;
            distance = 1;
        }
        double directionX = awayX / distance;
        double directionY = awayY / distance;
        if (tryRetreatStep(current, directionX, directionY, space)) {
            return;
        }
        if (directionX != 0 && tryRetreatStep(current, Math.signum(directionX), 0, space)) {
            return;
        }
        if (directionY != 0) {
            tryRetreatStep(current, 0, Math.signum(directionY), space);
        }
    }

    /**
     * Takes one full step if the space allows it. Unlike a chase step, it may end overlapping
     * the threat, so an enemy already on top of the player can still back out.
     */
    private boolean tryRetreatStep(Hitbox current, double directionX, double directionY,
                                   MovementSpace space) {
        return tryMoveBy(current, directionX * speed, directionY * speed, space);
    }

    /**
     * Moves one tick toward a point, for an enemy following a route worked out elsewhere (for
     * example, from one map tile to the next around a wall). The point is where its top-left
     * corner should end up.
     *
     * <p>It moves at most {@code speed} pixels and never past the point. If that step is not
     * allowed, it tries the horizontal part alone and then the vertical part alone, so it can
     * slide past a corner; if none is allowed it stays put. A defeated enemy does not move.
     * Like {@link #retreatFrom(Hitbox, MovementSpace)}, this ends any obstacle following
     * started by {@link #pursue(Hitbox, MovementSpace)}.
     *
     * @param goalLeft where the left edge should end up, in pixels
     * @param goalTop  where the top edge should end up, in pixels
     * @param space    decides which steps are allowed
     */
    public void moveToward(double goalLeft, double goalTop, MovementSpace space) {
        moving = false;
        if (defeated) {
            return;
        }
        followingObstacle = false;
        double deltaX = goalLeft - left;
        double deltaY = goalTop - top;
        double distance = Math.hypot(deltaX, deltaY);
        if (distance == 0) {
            return;
        }
        double length = Math.min(speed, distance);
        Hitbox current = getHitbox();
        if (tryMoveBy(current, deltaX / distance * length, deltaY / distance * length, space)) {
            return;
        }
        // Blocked, usually by a corner or a neighbour: slide along one axis at a time.
        double slideX = Math.signum(deltaX) * Math.min(speed, Math.abs(deltaX));
        if (slideX != 0 && tryMoveBy(current, slideX, 0, space)) {
            return;
        }
        double slideY = Math.signum(deltaY) * Math.min(speed, Math.abs(deltaY));
        if (slideY != 0) {
            tryMoveBy(current, 0, slideY, space);
        }
    }

    /** Moves by the given offset if the space allows it, whatever else is there. */
    private boolean tryMoveBy(Hitbox current, double offsetX, double offsetY,
                              MovementSpace space) {
        Hitbox next = new Hitbox(left + offsetX, top + offsetY, width, height);
        if (!space.canOccupy(current, next)) {
            return false;
        }
        left = next.getX();
        top = next.getY();
        moving = true;
        updateFacing(offsetX);
        return true;
    }

    /**
     * Moves straight toward a point through the air, for a jump: walls, water and other mobs
     * do not block it, since it passes over them. It moves at most {@code maxStep} pixels and
     * never past the point. A defeated enemy does not move. Like
     * {@link #moveToward(double, double, MovementSpace)}, this ends any obstacle following.
     *
     * @param goalLeft where the left edge should end up, in pixels
     * @param goalTop  where the top edge should end up, in pixels
     * @param maxStep  the longest distance to move this tick, in pixels; finite and not
     *                 negative
     * @throws IllegalArgumentException if a value is not finite or the step is negative
     */
    public void flyToward(double goalLeft, double goalTop, double maxStep) {
        if (!Double.isFinite(goalLeft) || !Double.isFinite(goalTop)
                || !Double.isFinite(maxStep) || maxStep < 0) {
            throw new IllegalArgumentException("Invalid flight step");
        }
        moving = false;
        if (defeated) {
            return;
        }
        followingObstacle = false;
        double deltaX = goalLeft - left;
        double deltaY = goalTop - top;
        double distance = Math.hypot(deltaX, deltaY);
        if (distance == 0 || maxStep == 0) {
            return;
        }
        double length = Math.min(maxStep, distance);
        left = left + deltaX / distance * length;
        top = top + deltaY / distance * length;
        moving = true;
        updateFacing(deltaX);
    }

    /**
     * Locks the current move's aim on a point and turns to face it horizontally. The aim
     * direction is the unit vector from the enemy's centre to the point; if the point is the
     * centre itself, it is straight ahead the way the enemy faces.
     *
     * @param pointX the point's x, in pixels
     * @param pointY the point's y, in pixels
     * @throws IllegalArgumentException if a coordinate is not finite
     */
    public void aimAt(double pointX, double pointY) {
        if (!Double.isFinite(pointX) || !Double.isFinite(pointY)) {
            throw new IllegalArgumentException("Aim must be finite");
        }
        Hitbox body = getHitbox();
        double deltaX = pointX - body.getCenterX();
        double deltaY = pointY - body.getCenterY();
        double length = Math.hypot(deltaX, deltaY);
        aimX = pointX;
        aimY = pointY;
        if (length == 0) {
            aimDirectionX = 1;
            if (facingLeft) {
                aimDirectionX = -1;
            }
            aimDirectionY = 0;
            return;
        }
        aimDirectionX = deltaX / length;
        aimDirectionY = deltaY / length;
        updateFacing(deltaX);
    }

    /**
     * Returns the x of the point the latest aim was locked on.
     *
     * @return the x, in pixels; 0 if never aimed
     */
    public double getAimX() {
        return aimX;
    }

    /**
     * Returns the y of the point the latest aim was locked on.
     *
     * @return the y, in pixels; 0 if never aimed
     */
    public double getAimY() {
        return aimY;
    }

    /**
     * Returns the x part of the unit direction the latest aim points in.
     *
     * @return between -1 and 1; 1 (to the right) if never aimed
     */
    public double getAimDirectionX() {
        return aimDirectionX;
    }

    /**
     * Returns the y part of the unit direction the latest aim points in.
     *
     * @return between -1 and 1; 0 if never aimed
     */
    public double getAimDirectionY() {
        return aimDirectionY;
    }

    /**
     * Claims the spot this enemy is about to land on, so other enemies keep their distance from
     * it while this one is in the air. Like the danger zone, the claim lasts until replaced, or
     * the attack starts, ends or is cut off by defeat.
     *
     * @param spot the hitbox this enemy will have once it lands
     * @throws NullPointerException if the spot is null
     */
    public void reserveSpot(Hitbox spot) {
        if (spot == null) {
            throw new NullPointerException("Reserved spot must not be null");
        }
        reservedSpot = spot;
    }

    /**
     * Returns the spot this enemy has claimed to land on, if any.
     *
     * @return the claimed spot, or empty if none is claimed
     */
    public Optional<Hitbox> getReservedSpot() {
        return Optional.ofNullable(reservedSpot);
    }

    /**
     * Marks the area the blow being wound up will hit, so the player can see it coming. It
     * stays marked until replaced or cleared, or the attack starts, ends or is cut off by
     * defeat.
     *
     * @param zone the area
     * @throws NullPointerException if the zone is null
     */
    public void markDangerZone(Hitbox zone) {
        if (zone == null) {
            throw new NullPointerException("Danger zone must not be null");
        }
        dangerZone = zone;
    }

    /** Clears the danger zone, for example once the blow has landed. */
    public void clearDangerZone() {
        dangerZone = null;
    }

    /**
     * Returns the area the blow being wound up will hit.
     *
     * @return the area, or empty when none is marked
     */
    public Optional<Hitbox> getDangerZone() {
        return Optional.ofNullable(dangerZone);
    }

    /**
     * Records whether the enemy's body touched the player on its latest turn.
     *
     * @param touching {@code true} if it touched the player
     */
    public void setTouchingPlayer(boolean touching) {
        touchingPlayer = touching;
    }

    /**
     * Returns whether the enemy's body touched the player on its latest turn, as last recorded.
     *
     * @return {@code true} if it touched the player; {@code false} for a new enemy
     */
    public boolean isTouchingPlayer() {
        return touchingPlayer;
    }

    /**
     * Sets how high above the ground the enemy is, mid-jump. Its hitbox stays on the ground
     * (lift only changes how it is drawn and whether it is airborne).
     *
     * @param height the height, in pixels; finite and not negative
     * @throws IllegalArgumentException if the height is negative or not finite
     */
    public void setLift(double height) {
        if (!Double.isFinite(height) || height < 0) {
            throw new IllegalArgumentException("Lift must be finite and not negative");
        }
        lift = height;
    }

    /**
     * Returns how high above the ground the enemy is.
     *
     * @return the height, in pixels; 0 on the ground
     */
    public double getLift() {
        return lift;
    }

    /**
     * Returns whether the enemy is in the air, mid-jump.
     *
     * @return {@code true} while its lift is above 0
     */
    public boolean isAirborne() {
        return lift > 0;
    }

    /** Stays where it is this tick, for example while aiming or swinging. */
    public void standStill() {
        moving = false;
    }

    /**
     * Turns to face a target horizontally without moving.
     *
     * @param target the hitbox to face
     */
    public void faceToward(Hitbox target) {
        updateFacing(target.getCenterX() - getHitbox().getCenterX());
    }

    /**
     * Returns which kind of mob this is.
     *
     * @return the type ID, such as {@code "slime"}
     */
    public String getTypeId() {
        return typeId;
    }

    /** Counts one more tick since the defeat. Does nothing if the enemy is not defeated. */
    public void advanceDefeatTimer() {
        if (defeated) {
            ticksSinceDefeat = ticksSinceDefeat + 1;
        }
    }

    /**
     * Returns how many ticks have been counted since the defeat.
     *
     * @return 0 when not defeated or just defeated, then 1, 2, ... per
     *     {@link #advanceDefeatTimer()} call
     */
    public int getTicksSinceDefeat() {
        return ticksSinceDefeat;
    }

    /**
     * Returns this enemy's current hitbox.
     *
     * @return a new immutable hitbox at the current position
     */
    public Hitbox getHitbox() {
        return new Hitbox(left, top, width, height);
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
     * Returns the speed.
     *
     * @return largest distance moved per tick, in pixels
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns whether the enemy moved during its latest pursue call.
     *
     * @return {@code true} if it moved; {@code false} if it was touching the target, was
     *     blocked in every direction, is defeated, or has not pursued yet
     */
    public boolean isMoving() {
        return moving;
    }

    /**
     * Returns whether the enemy's latest horizontal movement was to the left.
     *
     * @return {@code true} if facing left; {@code false} if facing right (the initial facing)
     */
    public boolean isFacingLeft() {
        return facingLeft;
    }
}
