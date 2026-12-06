package interface_adapter.enemy_wave;

/**
 * Immutable, display-ready values for drawing one mob missile, such as an arrow or a
 * shockwave: what kind it is, where its centre is, which way it is heading and how long it has
 * been flying.
 */
public class EnemyProjectileDisplayData {
    /** Type ID of missiles created without one: the skeleton archer's arrow. */
    public static final String ARROW = "arrow";

    private final String typeId;
    private final int centerX;
    private final int centerY;
    private final double angleRadians;
    private final int ticksInFlight;

    /**
     * Creates the display values of an arrow that has just been fired.
     *
     * @param centerX      horizontal centre, in screen pixels
     * @param centerY      vertical centre, in screen pixels
     * @param angleRadians direction of flight; 0 points right and angles grow clockwise on screen
     */
    public EnemyProjectileDisplayData(int centerX, int centerY, double angleRadians) {
        this(ARROW, centerX, centerY, angleRadians, 0);
    }

    /**
     * Creates the display values.
     *
     * @param typeId        what kind of missile it is, such as {@code "shockwave"}
     * @param centerX       horizontal centre, in screen pixels
     * @param centerY       vertical centre, in screen pixels
     * @param angleRadians  direction of flight; 0 points right and angles grow clockwise on
     *                      screen
     * @param ticksInFlight ticks since it was fired, for animating it
     */
    public EnemyProjectileDisplayData(String typeId, int centerX, int centerY,
                                      double angleRadians, int ticksInFlight) {
        this.typeId = typeId;
        this.centerX = centerX;
        this.centerY = centerY;
        this.angleRadians = angleRadians;
        this.ticksInFlight = ticksInFlight;
    }

    /**
     * Returns what kind of missile it is, so the view can pick its sprite.
     *
     * @return the type ID, such as {@code "arrow"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns how long it has been flying, so the view can animate it.
     *
     * @return ticks since it was fired
     */
    public int getTicksInFlight() {
        return ticksInFlight;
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
