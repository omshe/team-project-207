package use_case.update_game;

/** The player's input for one tick: which direction they want to move (-1, 0 or 1 on each axis). */
public class UpdateGameInputData {
    private final int moveX;
    private final int moveY;

    /**
     * Creates the input for one tick.
     *
     * @param moveX -1 for left, 1 for right, 0 for no horizontal movement
     * @param moveY -1 for up, 1 for down, 0 for no vertical movement
     */
    public UpdateGameInputData(int moveX, int moveY) {
        this.moveX = moveX;
        this.moveY = moveY;
    }

    /**
     * Returns the requested horizontal direction.
     *
     * @return -1 for left, 1 for right, 0 for no horizontal movement
     */
    public int getMoveX() {
        return moveX;
    }

    /**
     * Returns the requested vertical direction.
     *
     * @return -1 for up, 1 for down, 0 for no vertical movement
     */
    public int getMoveY() {
        return moveY;
    }
}
