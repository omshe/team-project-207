package entity;

/**
 * The player character. Holds only data and rules (position, size, speed, facing, health).
 * Knows nothing about Swing, threads or the screen.
 *
 * <p><b>Health.</b> New players start at maximum health; continued players use saved living health.
 * {@link #takeDamage(int)} lowers
 * it, never below 0, and {@link #heal(int)} restores it, never above the maximum. At 0 the
 * player is defeated: {@link #isAlive()} turns false for good, and a defeated player no longer
 * moves, takes damage or heals.
 *
 * <p><b>Knockback.</b> {@link #knockBack(double, double, double, int)} pushes the player a set
 * distance over a set number of ticks. While the push lasts the player is <em>stunned</em>:
 * each {@link #move(int, int, TileMap)} call slides it one equal part of the push and ignores
 * the requested direction, then control returns. Walls, water and the map edge stop the push
 * just as they stop walking. A push on its own is harmless, such as a shove or
 * a blow the player's shield took. {@link #takeHit(int, double, double, double, int)} is a
 * blow that lands: it removes health and pushes, and while that push lasts the player is
 * <em>hurt</em> ({@link #isHurt()}).
 *
 * <p><b>Two boxes.</b> Mobs and missiles hit the whole square box ({@link #getHitbox()}), but
 * walls, water and the map edge stop only the feet ({@link #getFeetHitbox()}), so the wizard
 * can walk right up to a wall with its head and body drawn over it.
 */
public class Player {
    /** Health used by the constructor that does not take one: the game's starting health. */
    public static final int DEFAULT_MAX_HEALTH = 10;

    private double positionX;
    private double positionY;
    private final int size;
    /** Size of the box at the bottom of the body that walls, water and the map edge stop. */
    private final int feetWidth;
    private final int feetHeight;
    private final double speed;
    private boolean facingLeft;
    private boolean moving;
    private final int maxHealth;
    private int health;
    /** Distance the knockback still moves the player each tick, in pixels. */
    private double knockbackStepX;
    private double knockbackStepY;
    /** Ticks of knockback left; while above 0 the player is stunned. */
    private int knockbackTicksLeft;
    /** Whether the current knockback came with lost health, so the player is hurt. */
    private boolean knockbackHurts;

    /**
     * Creates a player with {@link #DEFAULT_MAX_HEALTH} health that starts facing right and not
     * moving.
     *
     * @param x     starting x position (top-left corner, in pixels)
     * @param y     starting y position (top-left corner, in pixels)
     * @param size  width and height of the player box, in pixels
     * @param speed distance moved per tick, in pixels
     */
    public Player(double x, double y, int size, double speed) {
        this(x, y, size, speed, DEFAULT_MAX_HEALTH);
    }

    /**
     * Creates a player at full health that starts facing right and not moving.
     *
     * @param x         starting x position (top-left corner, in pixels)
     * @param y         starting y position (top-left corner, in pixels)
     * @param size      width and height of the player box, in pixels
     * @param speed     distance moved per tick, in pixels
     * @param maxHealth starting and largest health; must be at least 1
     * @throws IllegalArgumentException if {@code maxHealth} is below 1
     */
    public Player(double x, double y, int size, double speed, int maxHealth) {
        this(x, y, size, speed, maxHealth, maxHealth);
    }

    /**
     * Creates a fresh living player with saved health and no movement or knockback state. Its
     * whole box collides with the terrain.
     *
     * @param x normal starting x position in pixels
     * @param y normal starting y position in pixels
     * @param size width and height of the player box in pixels
     * @param speed movement distance per tick in pixels
     * @param maxHealth positive maximum health
     * @param initialHealth saved health, from one through maxHealth
     * @throws IllegalArgumentException if maximum or initial health is out of range
     */
    public Player(double x, double y, int size, double speed, int maxHealth, int initialHealth) {
        this(x, y, size, speed, maxHealth, initialHealth, size, size);
    }

    /**
     * Creates a fresh living player whose feet, not its whole box, collide with the terrain. The
     * feet are a box of the given size, centred along the bottom of the player box (see
     * {@link #getFeetHitbox()}), so the rest of the body may overlap walls and water.
     *
     * @param x normal starting x position in pixels
     * @param y normal starting y position in pixels
     * @param size width and height of the player box in pixels
     * @param speed movement distance per tick in pixels
     * @param maxHealth positive maximum health
     * @param initialHealth saved health, from one through maxHealth
     * @param feetWidth width of the feet box in pixels, from 1 through {@code size}
     * @param feetHeight height of the feet box in pixels, from 1 through {@code size}
     * @throws IllegalArgumentException if maximum or initial health is out of range, or the feet
     *     box is empty or larger than the player box
     */
    public Player(double x, double y, int size, double speed, int maxHealth, int initialHealth,
                  int feetWidth, int feetHeight) {
        if (feetWidth < 1 || feetWidth > size || feetHeight < 1 || feetHeight > size) {
            throw new IllegalArgumentException("The feet must fit inside the player box.");
        }
        if (maxHealth < 1) {
            throw new IllegalArgumentException("Player health must be at least 1, got "
                    + maxHealth);
        }
        if (initialHealth < 1 || initialHealth > maxHealth) {
            throw new IllegalArgumentException("Initial health must be within the living range.");
        }
        this.positionX = x;
        this.positionY = y;
        this.size = size;
        this.feetWidth = feetWidth;
        this.feetHeight = feetHeight;
        this.speed = speed;
        this.maxHealth = maxHealth;
        this.health = initialHealth;
    }

    /**
     * Moves the player one tick in the given direction over the given terrain.
     *
     * <p>Diagonal movement is normalized so it is not faster. The step is taken along x first
     * and then along y, and the terrain limits each part separately: the player's feet
     * ({@link #getFeetHitbox()}) stop flush against non-walkable tiles and the map edge, and
     * slide along them when moving diagonally. Moving sideways turns the player to face that
     * way, even when the way is blocked; moving straight up or down keeps the old facing.
     * {@link #isMoving()} reports whether a direction was requested, not whether the position
     * changed.
     *
     * <p>A defeated player does not move. A stunned player ignores the direction and slides
     * one tick of its knockback instead (see {@link #knockBack(double, double, double, int)}).
     * The terrain limits that slide in the same way, so a blow never pushes the player into a
     * wall, into water or off the map; the push still lasts its full number of ticks.
     *
     * @param dx      horizontal direction: -1 (left), 0 or 1 (right)
     * @param dy      vertical direction: -1 (up), 0 or 1 (down)
     * @param terrain the non-null map the player walks on
     */
    public void move(int dx, int dy, TileMap terrain) {
        if (isAlive() && isStunned()) {
            moving = false;
            step(knockbackStepX, knockbackStepY, terrain);
            knockbackTicksLeft = knockbackTicksLeft - 1;
            return;
        }
        moving = isAlive() && (dx != 0 || dy != 0);
        if (!moving) {
            return;
        }
        if (dx < 0) {
            facingLeft = true;
        }
        if (dx > 0) {
            facingLeft = false;
        }
        double length = Math.sqrt(dx * dx + dy * dy);
        step(dx / length * speed, dy / length * speed, terrain);
    }

    /** Moves along x and then along y, each part stopping the feet at blocked terrain. */
    private void step(double deltaX, double deltaY, TileMap terrain) {
        positionX += terrain.limitHorizontalMove(getFeetHitbox(), deltaX);
        positionY += terrain.limitVerticalMove(getFeetHitbox(), deltaY);
    }

    /**
     * Keeps the player inside a world of the given size.
     *
     * @param worldWidth the world's width, in pixels
     * @param worldHeight the world's height, in pixels
     */
    public void clampTo(int worldWidth, int worldHeight) {
        positionX = Math.max(0, Math.min(positionX, worldWidth - size));
        positionY = Math.max(0, Math.min(positionY, worldHeight - size));
    }

    /**
     * Returns the player's horizontal position.
     *
     * @return the x of the player box's top-left corner, in pixels
     */
    public double getX() {
        return positionX;
    }

    /**
     * Returns the player's vertical position.
     *
     * @return the y of the player box's top-left corner, in pixels
     */
    public double getY() {
        return positionY;
    }

    /**
     * Returns the player's size.
     *
     * @return the width and height of the player box, in pixels
     */
    public int getSize() {
        return size;
    }

    /**
     * Returns the player's whole square box, which mobs, missiles and spawn rules collide with.
     *
     * @return a new immutable hitbox at the current position
     */
    public Hitbox getHitbox() {
        return new Hitbox(positionX, positionY, size, size);
    }

    /**
     * Returns the box at the player's feet: the only part that walls, water and the map edge
     * stop. It is centred along the bottom edge of {@link #getHitbox()}, and is the whole box
     * for a player created without a feet size.
     *
     * @return a new immutable hitbox at the current position
     */
    public Hitbox getFeetHitbox() {
        return new Hitbox(positionX + (size - feetWidth) / 2.0,
                positionY + size - feetHeight, feetWidth, feetHeight);
    }

    /**
     * Lowers the player's health by the given amount, never below 0. A defeated player ignores
     * further damage.
     *
     * @param amount how much health to remove; must not be negative
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Damage must not be negative, got " + amount);
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            moving = false;
        }
    }

    /**
     * Starts a harmless push away from a hit: the player is stunned but not hurt. The push
     * replaces any knockback still going on, and does nothing to a defeated player or when the
     * distance or duration is 0.
     *
     * <p>The push points along ({@code awayX}, {@code awayY}); only the direction of that vector
     * matters. If it has no length (the attacker is exactly on the player), the player is pushed
     * backwards, away from the way it faces.
     *
     * @param awayX    horizontal part of the push direction
     * @param awayY    vertical part of the push direction
     * @param distance how far the push moves the player in total, in pixels; must be finite and
     *                 not negative
     * @param ticks    over how many ticks the push is spread, and so how long the player is
     *                 stunned; must not be negative
     * @throws IllegalArgumentException if a direction part is not finite, the distance is not
     *     finite or negative, or the tick count is negative
     */
    public void knockBack(double awayX, double awayY, double distance, int ticks) {
        requireValidKnockback(awayX, awayY, distance, ticks);
        if (!isAlive() || distance == 0 || ticks == 0) {
            return;
        }
        double length = Math.hypot(awayX, awayY);
        double directionX = awayX / length;
        double directionY = awayY / length;
        if (length == 0) {
            // Pushed from straight in front: slide backwards.
            directionX = 1;
            if (!facingLeft) {
                directionX = -1;
            }
            directionY = 0;
        }
        knockbackStepX = directionX * distance / ticks;
        knockbackStepY = directionY * distance / ticks;
        knockbackTicksLeft = ticks;
        knockbackHurts = false;
    }

    /**
     * Lands a blow on the player: removes health as {@link #takeDamage(int)} does, then pushes
     * it as {@link #knockBack(double, double, double, int)} does. If the blow removed health and
     * the push started, the player is hurt for as long as the push lasts.
     *
     * @param damage   how much health to remove; must not be negative
     * @param awayX    horizontal part of the push direction
     * @param awayY    vertical part of the push direction
     * @param distance how far the push moves the player in total, in pixels
     * @param ticks    over how many ticks the push is spread
     * @throws IllegalArgumentException if the damage is negative, or the push is invalid as
     *     described for {@link #knockBack(double, double, double, int)}; the player is then left
     *     unchanged
     */
    public void takeHit(int damage, double awayX, double awayY, double distance, int ticks) {
        // Check the whole blow first, so a rejected one changes nothing.
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative, got " + damage);
        }
        requireValidKnockback(awayX, awayY, distance, ticks);
        int healthBefore = health;
        takeDamage(damage);
        knockBack(awayX, awayY, distance, ticks);
        boolean lostHealth = health < healthBefore;
        if (lostHealth && isStunned()) {
            knockbackHurts = true;
        }
    }

    /** Rejects a push with a direction or distance that is not finite, or a negative size. */
    private static void requireValidKnockback(double awayX, double awayY, double distance,
                                              int ticks) {
        if (!Double.isFinite(awayX) || !Double.isFinite(awayY) || !Double.isFinite(distance)
                || distance < 0 || ticks < 0) {
            throw new IllegalArgumentException("Knockback must be finite and not negative");
        }
    }

    /**
     * Returns whether a knockback is still pushing the player, so it cannot be steered.
     *
     * @return {@code true} while knockback ticks remain
     */
    public boolean isStunned() {
        return knockbackTicksLeft > 0;
    }

    /**
     * Returns whether the player is being knocked back by a blow that cost it health, as
     * opposed to a harmless push.
     *
     * @return {@code true} while the push from {@link #takeHit} lasts; {@code false} during a
     *     harmless push or when not pushed at all
     */
    public boolean isHurt() {
        return isStunned() && knockbackHurts;
    }

    /**
     * Restores health, never above the maximum. A defeated player cannot be healed.
     *
     * @param amount how much health to restore; must not be negative
     * @return how much health was actually restored: {@code amount}, or less when that would
     *     pass the maximum, or 0 for a defeated player
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public int heal(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Healing must not be negative, got " + amount);
        }
        if (!isAlive()) {
            return 0;
        }
        int restored = Math.min(amount, maxHealth - health);
        health = health + restored;
        return restored;
    }

    /**
     * Returns whether the player still has health left.
     *
     * @return {@code false} once health has reached 0; it never becomes {@code true} again
     */
    public boolean isAlive() {
        return health > 0;
    }

    /**
     * Returns the player's current health.
     *
     * @return between 0 and {@link #getMaxHealth()}
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the health the player started with.
     *
     * @return the largest health the player can have, at least 1
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * True if the player last turned left; players start facing right.
     *
     * @return true if the player faces left
     */
    public boolean isFacingLeft() {
        return facingLeft;
    }

    /**
     * True if the player was asked to move on the most recent tick.
     *
     * @return true if the player was asked to move on the most recent tick
     */
    public boolean isMoving() {
        return moving;
    }
}
