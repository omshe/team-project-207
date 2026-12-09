package use_case.update_game;

/** What the view needs to know after a tick. */
public class UpdateGameOutputData {
    private final double playerX;
    private final double playerY;
    private final int playerSize;
    private final boolean playerMoving;
    private final boolean playerFacingLeft;
    private final int playerHealth;
    private final int playerMaxHealth;
    private final boolean playerHurt;

    /**
     * Creates the result of one tick.
     *
     * @param playerX          the player's x (top-left corner), in pixels
     * @param playerY          the player's y (top-left corner), in pixels
     * @param playerSize       width and height of the player box, in pixels
     * @param playerMoving     whether the player was asked to move this tick
     * @param playerFacingLeft whether the player faces left
     * @param playerHealth     the player's current health, between 0 and {@code playerMaxHealth}
     * @param playerMaxHealth  the player's starting health, at least 1
     * @param playerHurt       whether a blow that cost health is still knocking the player back
     */
    public UpdateGameOutputData(double playerX, double playerY, int playerSize,
                                boolean playerMoving, boolean playerFacingLeft,
                                int playerHealth, int playerMaxHealth, boolean playerHurt) {
        this.playerX = playerX;
        this.playerY = playerY;
        this.playerSize = playerSize;
        this.playerMoving = playerMoving;
        this.playerFacingLeft = playerFacingLeft;
        this.playerHealth = playerHealth;
        this.playerMaxHealth = playerMaxHealth;
        this.playerHurt = playerHurt;
    }

    /**
     * Returns the player's horizontal position.
     *
     * @return the player's x (top-left corner), in pixels
     */
    public double getPlayerX() {
        return playerX;
    }

    /**
     * Returns the player's vertical position.
     *
     * @return the player's y (top-left corner), in pixels
     */
    public double getPlayerY() {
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
     * Reports whether the player was asked to move this tick.
     *
     * @return true if the player was asked to move this tick
     */
    public boolean isPlayerMoving() {
        return playerMoving;
    }

    /**
     * Reports whether the player faces left.
     *
     * @return true if the player faces left
     */
    public boolean isPlayerFacingLeft() {
        return playerFacingLeft;
    }

    /**
     * Returns the player's current health.
     *
     * @return between 0 and {@link #getPlayerMaxHealth()}
     */
    public int getPlayerHealth() {
        return playerHealth;
    }

    /**
     * Returns the player's starting health.
     *
     * @return at least 1
     */
    public int getPlayerMaxHealth() {
        return playerMaxHealth;
    }

    /**
     * Returns whether a blow that cost health is still knocking the player back. A harmless
     * push, such as a blow the shield took, does not count.
     *
     * @return {@code true} while the player is hurt
     */
    public boolean isPlayerHurt() {
        return playerHurt;
    }

    /**
     * Returns whether the player has been defeated.
     *
     * @return {@code true} once the player's health is 0
     */
    public boolean isPlayerDefeated() {
        return playerHealth == 0;
    }
}
