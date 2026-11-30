package entity;

/**
 * The player character. Holds only data and rules (position, size, speed, facing, health).
 * Knows nothing about Swing, threads or the screen.
 *
 * <p><b>Health.</b> The player starts with its maximum health. {@link #takeDamage(int)} lowers
 * it, never below 0. At 0 the player is defeated: {@link #isAlive()} turns false for good, and a
 * defeated player no longer moves or takes damage.
 */
public class Player {
    /** Health used by the constructor that does not take one: the game's starting health. */
    public static final int DEFAULT_MAX_HEALTH = 10;

    private double positionX;
    private double positionY;
    private final int size;
    private final double speed;
    private boolean facingLeft;
    private boolean moving;
    private final int maxHealth;
    private int health;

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
        if (maxHealth < 1) {
            throw new IllegalArgumentException("Player health must be at least 1, got "
                    + maxHealth);
        }
        this.positionX = x;
        this.positionY = y;
        this.size = size;
        this.speed = speed;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    /**
     * Moves the player one tick in the given direction.
     * dx and dy are -1, 0 or 1. Diagonal movement is normalized so it is not faster.
     * Moving sideways turns the player to face that way; moving straight up or down keeps the old
     * facing. A defeated player does not move.
     *
     * @param dx horizontal direction: -1 (left), 0 or 1 (right)
     * @param dy vertical direction: -1 (up), 0 or 1 (down)
     */
    public void move(int dx, int dy) {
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
        positionX += dx / length * speed;
        positionY += dy / length * speed;
    }

    /** Keeps the player inside a world of the given size. */
    public void clampTo(int worldWidth, int worldHeight) {
        positionX = Math.max(0, Math.min(positionX, worldWidth - size));
        positionY = Math.max(0, Math.min(positionY, worldHeight - size));
    }

    public double getX() {
        return positionX;
    }

    public double getY() {
        return positionY;
    }

    public int getSize() {
        return size;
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

    /** True if the player last turned left; players start facing right. */
    public boolean isFacingLeft() {
        return facingLeft;
    }

    /** True if the player was asked to move on the most recent tick. */
    public boolean isMoving() {
        return moving;
    }
}
