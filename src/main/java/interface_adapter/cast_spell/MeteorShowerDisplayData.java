package interface_adapter.cast_spell;

import java.util.List;

/** Immutable shower geometry and age without live entity references or artwork choices. */
public final class MeteorShowerDisplayData {
    private final long castId;
    private final double centerX;
    private final double centerY;
    private final double radius;
    private final int ageTicks;
    private final List<Landing> landings;

    /**
     * Copies a shower for presentation without exposing domain state.
     *
     * @param castId nonnegative session-local identity
     * @param centerX finite captured world x
     * @param centerY finite captured world y
     * @param radius positive finite circle radius
     * @param ageTicks nonnegative age at this update
     * @param landings immutable-value world schedule, defensively copied
     * @throws NullPointerException if the list or an element is null
     * @throws IllegalArgumentException if identity, geometry or age is invalid
     */
    public MeteorShowerDisplayData(long castId, double centerX, double centerY, double radius,
                                 int ageTicks, List<Landing> landings) {
        if (castId < 0 || ageTicks < 0 || !Double.isFinite(centerX)
                || !Double.isFinite(centerY) || !Double.isFinite(radius) || radius <= 0) {
            throw new IllegalArgumentException("Invalid meteor snapshot");
        }
        this.castId = castId;
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
        this.ageTicks = ageTicks;
        this.landings = List.copyOf(landings);
    }

    /**
     * Returns the nonnegative session-local cast identity.
     *
     * @return the nonnegative session-local cast identity
     */
    public long getCastId() {
        return castId;
    }

    /**
     * Returns the captured finite world x.
     *
     * @return the captured finite world x
     */
    public double getCenterX() {
        return centerX;
    }

    /**
     * Returns the captured finite world y.
     *
     * @return the captured finite world y
     */
    public double getCenterY() {
        return centerY;
    }

    /**
     * Returns the positive world-pixel circle radius.
     *
     * @return the positive world-pixel circle radius
     */
    public double getRadius() {
        return radius;
    }

    /**
     * Returns the nonnegative cast age in simulation ticks.
     *
     * @return the nonnegative cast age in simulation ticks
     */
    public int getAgeTicks() {
        return ageTicks;
    }

    /**
     * Returns the immutable world landing schedule.
     *
     * @return the immutable world landing schedule
     */
    public List<Landing> getLandings() {
        return landings;
    }

    /** One immutable landing position and its relative impact tick. */
    public static final class Landing {
        private final double worldX;
        private final double worldY;
        private final int dueTick;

        /**
         * Captures one landing without an enemy or rendering reference.
         *
         * @param x finite landing world x
         * @param y finite landing world y
         * @param dueTick nonnegative impact tick relative to cast acceptance
         * @throws IllegalArgumentException if coordinates or time are invalid
         */
        public Landing(double x, double y, int dueTick) {
            if (!Double.isFinite(x) || !Double.isFinite(y) || dueTick < 0) {
                throw new IllegalArgumentException("Invalid landing snapshot");
            }
            this.worldX = x;
            this.worldY = y;
            this.dueTick = dueTick;
        }

        /**
         * Returns the finite landing world x.
         *
         * @return the finite landing world x
         */
        public double getX() {
            return worldX;
        }

        /**
         * Returns the finite landing world y.
         *
         * @return the finite landing world y
         */
        public double getY() {
            return worldY;
        }

        /**
         * Returns the nonnegative relative impact tick.
         *
         * @return the nonnegative relative impact tick
         */
        public int getDueTick() {
            return dueTick;
        }
    }
}
