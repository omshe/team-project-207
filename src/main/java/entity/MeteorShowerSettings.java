package entity;

import java.util.ArrayList;
import java.util.List;

/** Immutable gameplay settings and the captured medium-preview landing pattern. */
public final class MeteorShowerSettings {
    // Due ticks at 60 Hz and offsets from the approved (525, 330) preview centre.
    private static final int[][] REFERENCE = {
        {60, 58, 76}, {72, -70, -15}, {73, -34, 127}, {87, -107, -19},
        {88, 65, 70}, {100, 141, 51}, {104, 205, -30}, {114, 184, -41},
        {127, -146, 60}, {140, 52, 166}, {154, -157, -91}, {167, -113, 160},
        {181, -46, 43}, {183, -70, -15}, {194, -215, 9}, {199, 65, 70},
        {208, 7, -81}, {215, 205, -30}, {221, -26, -201}, {234, 71, -151},
        {248, 36, 0}, {261, 102, -65}, {275, -65, -125}, {288, 160, 135}
    };
    private final double radius;
    private final double splashSize;
    private final int damage;
    private final int durationTicks;
    private final List<Landing> landings;

    /**
     * Creates gameplay settings without artwork or framework dependencies.
     *
     * @param radius positive finite overall circle radius in world pixels
     * @param splashSize positive finite side length of one square splash
     * @param damage positive health loss per eligible enemy per landing
     * @param durationTicks positive cast lifetime in simulation ticks
     * @param landings nonempty, ordered landings within the circle and lifetime
     * @throws NullPointerException if the list or an element is null
     * @throws IllegalArgumentException if a limit or landing is invalid
     */
    public MeteorShowerSettings(double radius, double splashSize, int damage,
                               int durationTicks, List<Landing> landings) {
        if (!positive(radius) || !positive(splashSize) || damage <= 0 || durationTicks <= 0) {
            throw new IllegalArgumentException("Meteor limits and damage must be positive");
        }
        this.landings = List.copyOf(landings);
        if (this.landings.isEmpty()) {
            throw new IllegalArgumentException("A shower needs at least one landing");
        }
        int previousTick = -1;
        for (Landing landing : this.landings) {
            if (landing.getDueTick() < previousTick || landing.getDueTick() >= durationTicks
                    || Math.hypot(landing.getOffsetX(), landing.getOffsetY()) > radius) {
                throw new IllegalArgumentException("Landings must fit the ordered cast schedule");
            }
            previousTick = landing.getDueTick();
        }
        this.radius = radius;
        this.splashSize = splashSize;
        this.damage = damage;
        this.durationTicks = durationTicks;
    }

    /**
     * Returns the literal accepted layout, with reference times rounded to 60 Hz ticks.
     *
     * @return an immutable list of 24 landings, including repeated positions
     */
    public static List<Landing> referenceLandings() {
        List<Landing> result = new ArrayList<>();
        for (int[] row : REFERENCE) {
            result.add(new Landing(row[0], row[1], row[2]));
        }
        return List.copyOf(result);
    }

    /**
     * Returns the overall shower radius.
     *
     * @return positive world-pixel radius
     */
    public double getRadius() {
        return radius;
    }

    /**
     * Returns the square side length for one local splash.
     *
     * @return positive world-pixel side length
     */
    public double getSplashSize() {
        return splashSize;
    }

    /**
     * Returns damage dealt once per enemy per landing.
     *
     * @return positive health loss
     */
    public int getDamage() {
        return damage;
    }

    /**
     * Returns the lifetime of one cast.
     *
     * @return positive simulation-tick duration
     */
    public int getDurationTicks() {
        return durationTicks;
    }

    /**
     * Returns the immutable landing schedule in processing order.
     *
     * @return nonempty immutable landing values
     */
    public List<Landing> getLandings() {
        return landings;
    }

    private static boolean positive(double value) {
        return Double.isFinite(value) && value > 0;
    }

    /** One immutable ground landing relative to a cast's captured centre. */
    public static final class Landing {
        private final int dueTick;
        private final double offsetX;
        private final double offsetY;

        /**
         * Creates one landing; coincident positions and equal times are allowed.
         *
         * @param dueTick nonnegative tick relative to cast acceptance
         * @param offsetX finite horizontal offset from the captured centre
         * @param offsetY finite vertical offset from the captured centre
         * @throws IllegalArgumentException if a time or coordinate is invalid
         */
        public Landing(int dueTick, double offsetX, double offsetY) {
            if (dueTick < 0 || !Double.isFinite(offsetX) || !Double.isFinite(offsetY)) {
                throw new IllegalArgumentException("Invalid meteor landing");
            }
            this.dueTick = dueTick;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }

        /**
         * Returns the landing's tick relative to acceptance.
         *
         * @return nonnegative due tick
         */
        public int getDueTick() {
            return dueTick;
        }

        /**
         * Returns the horizontal landing offset.
         *
         * @return finite world-pixel offset
         */
        public double getOffsetX() {
            return offsetX;
        }

        /**
         * Returns the vertical landing offset.
         *
         * @return finite world-pixel offset
         */
        public double getOffsetY() {
            return offsetY;
        }
    }
}
