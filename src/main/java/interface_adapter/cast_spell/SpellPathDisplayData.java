package interface_adapter.cast_spell;

import java.util.List;
import java.util.Objects;

/** One immutable, ordered world-space path ready for cosmetic playback. */
public final class SpellPathDisplayData {
    private static final int MIN_POINTS = 2;
    private final String spellId;
    private final List<Point> points;

    /**
     * Captures a path without selecting any artwork or animation timing.
     *
     * @param spellId the originating spell's stable identity
     * @param points caster position followed by one or more captured target positions
     * @throws NullPointerException if an identity, list or point is null
     * @throws IllegalArgumentException if the path has fewer than two points
     */
    public SpellPathDisplayData(String spellId, List<Point> points) {
        this.spellId = Objects.requireNonNull(spellId);
        this.points = List.copyOf(points);
        if (this.points.size() < MIN_POINTS) {
            throw new IllegalArgumentException("A spell path needs an origin and target");
        }
    }

    /**
     * Returns the originating spell's identity.
     *
     * @return the non-null stable spell ID
     */
    public String getSpellId() {
        return spellId;
    }

    /**
     * Returns the captured path, independent of later entity or camera motion.
     *
     * @return the unmodifiable list of immutable world points
     */
    public List<Point> getPoints() {
        return points;
    }

    /** A finite world position captured by the presenter without live entity access. */
    public static final class Point {
        private final double worldX;
        private final double worldY;

        /**
         * Captures one position without retaining a live entity.
         *
         * @param x finite world x coordinate
         * @param y finite world y coordinate
         * @throws IllegalArgumentException if either coordinate is nonfinite
         */
        public Point(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("Path coordinates must be finite");
            }
            worldX = x;
            worldY = y;
        }

        /**
         * Returns the horizontal world coordinate.
         *
         * @return the finite x coordinate
         */
        public double getX() {
            return worldX;
        }

        /**
         * Returns the vertical world coordinate.
         *
         * @return the finite y coordinate
         */
        public double getY() {
            return worldY;
        }
    }
}
