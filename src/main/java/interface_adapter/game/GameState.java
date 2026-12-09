package interface_adapter.game;

/** An immutable snapshot of everything the view draws. A new one is made every tick. */
public class GameState {
    private final int playerX;
    private final int playerY;
    private final int playerSize;
    private final PlayerAnimation playerAnimation;
    private final boolean playerFacingLeft;
    private final int playerAnimationTick;
    private final int playerHealth;
    private final int playerMaxHealth;

    /**
     * Creates a snapshot.
     *
     * @param playerX             world x of the player's left edge, rounded for display
     * @param playerY             world y of the player's top edge, rounded for display
     * @param playerSize          width and height of the player box, in pixels
     * @param playerAnimation     which animation to play
     * @param playerFacingLeft    whether to draw the player mirrored
     * @param playerAnimationTick how many ticks the current animation has been playing (0 on its
     *                            first tick)
     * @param playerHealth        the player's current health, between 0 and
     *                            {@code playerMaxHealth}
     * @param playerMaxHealth     the player's starting health, at least 1
     */
    public GameState(int playerX, int playerY, int playerSize, PlayerAnimation playerAnimation,
                     boolean playerFacingLeft, int playerAnimationTick, int playerHealth,
                     int playerMaxHealth) {
        this.playerX = playerX;
        this.playerY = playerY;
        this.playerSize = playerSize;
        this.playerAnimation = playerAnimation;
        this.playerFacingLeft = playerFacingLeft;
        this.playerAnimationTick = playerAnimationTick;
        this.playerHealth = playerHealth;
        this.playerMaxHealth = playerMaxHealth;
    }

    /**
     * Returns where the player's left edge is drawn.
     *
     * @return world x of the player's left edge, rounded for display
     */
    public int getPlayerX() {
        return playerX;
    }

    /**
     * Returns where the player's top edge is drawn.
     *
     * @return world y of the player's top edge, rounded for display
     */
    public int getPlayerY() {
        return playerY;
    }

    /**
     * Returns the player's size.
     *
     * @return the width and height of the player box, in pixels
     */
    public int getPlayerSize() {
        return playerSize;
    }

    /**
     * Returns which animation to play.
     *
     * @return the player's current animation
     */
    public PlayerAnimation getPlayerAnimation() {
        return playerAnimation;
    }

    /**
     * Reports whether to draw the player mirrored.
     *
     * @return true if the player faces left
     */
    public boolean isPlayerFacingLeft() {
        return playerFacingLeft;
    }

    /**
     * Returns how long the current animation has been playing.
     *
     * @return the number of ticks, 0 on the animation's first tick
     */
    public int getPlayerAnimationTick() {
        return playerAnimationTick;
    }

    /**
     * Returns the player's current health, for the health bar.
     *
     * @return between 0 and {@link #getPlayerMaxHealth()}
     */
    public int getPlayerHealth() {
        return playerHealth;
    }

    /**
     * Returns the player's starting health, for the health bar.
     *
     * @return at least 1
     */
    public int getPlayerMaxHealth() {
        return playerMaxHealth;
    }

    /**
     * Returns whether the player has been defeated, so the view can show the death screen.
     *
     * @return {@code true} when the player's health is 0
     */
    public boolean isPlayerDefeated() {
        return playerHealth == 0;
    }
}
