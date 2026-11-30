package interface_adapter.enemy_wave;

/**
 * Immutable, display-ready values for drawing one mob missile, such as an arrow: where its centre
 * is and which way it points.
 */
public class EnemyProjectileDisplayData {
    private final int centerX;
    private final int centerY;
    private final double angleRadians;

    /**
     * Creates the display values.
     *
     * @param centerX      horizontal centre, in screen pixels
     * @param centerY      vertical centre, in screen pixels
     * @param angleRadians direction of flight; 0 points right and angles grow clockwise on screen
     */
    public EnemyProjectileDisplayData(int centerX, int centerY, double angleRadians) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.angleRadians = angleRadians;
    }

    /**
     * Returns the horizontal centre.
     *
     * @return screen pixels
     */
    public int getCenterX() {
        return centerX;
    }

    /**
     * Returns the vertical centre.
     *
     * @return screen pixels
     */
    public int getCenterY() {
        return centerY;
    }

    /**
     * Returns the direction of flight.
     *
     * @return radians; 0 points right, and angles grow clockwise on screen
     */
    public double getAngleRadians() {
        return angleRadians;
    }
}
