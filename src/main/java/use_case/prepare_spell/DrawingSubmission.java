package use_case.prepare_spell;

import java.util.List;

/** Immutable original paths, capture geometry and world aim for one submission. */
public final class DrawingSubmission {
    // Minimum deliberate movement in logical surface pixels.
    private static final double MIN_TRACE = 6;
    private final long sessionId;
    private final long id;
    private final List<Stroke> strokes;
    private final Viewport viewport;
    private final Bounds bounds;
    private final Aim aim;

    DrawingSubmission(long sessionId, long id, List<Stroke> strokes,
                      Viewport viewport, Bounds bounds) {
        this.sessionId = sessionId;
        this.id = id;
        this.strokes = List.copyOf(strokes);
        this.viewport = viewport;
        this.bounds = bounds;
        this.aim = new Aim(viewport.worldX + bounds.centerX() * viewport.worldPerX,
                viewport.worldY + bounds.centerY() * viewport.worldPerY);
    }

    /**
     * Returns process-unique ID of the capture session.
     *
     * @return process-unique ID of the capture session
     */
    public long sessionId() {
        return sessionId;
    }

    /**
     * Returns monotonic submission ID within its capture session.
     *
     * @return monotonic submission ID within its capture session
     */
    public long id() {
        return id;
    }

    /**
     * Returns immutable strokes in pen-down order.
     *
     * @return immutable strokes in pen-down order
     */
    public List<Stroke> strokes() {
        return strokes;
    }

    /**
     * Returns fixed size, display scale and release-time world mapping.
     *
     * @return fixed size, display scale and release-time world mapping
     */
    public Viewport viewport() {
        return viewport;
    }

    /**
     * Returns bounds of all original points in surface coordinates.
     *
     * @return bounds of all original points in surface coordinates
     */
    public Bounds bounds() {
        return bounds;
    }

    /**
     * Returns world aim fixed at submission.
     *
     * @return world aim fixed at submission
     */
    public Aim aim() {
        return aim;
    }

    boolean hasMinimumTrace() {
        if (!bounds.hasMinimumSpan()) {
            return false;
        }
        double length = 0;
        for (Stroke stroke : strokes) {
            Point previous = stroke.points().get(0);
            for (Point point : stroke.points()) {
                length += Math.hypot(point.horizontal() - previous.horizontal(),
                        point.vertical() - previous.vertical());
                if (length >= MIN_TRACE) {
                    return true;
                }
                previous = point;
            }
        }
        return false;
    }

    /** Records a point in logical surface pixels and its input time in milliseconds. */
    public static final class Point {
        private final double horizontal;
        private final double vertical;
        private final long timeMillis;

        Point(double x, double y, long timeMillis) {
            this.horizontal = x;
            this.vertical = y;
            this.timeMillis = timeMillis;
        }

        /**
         * Returns logical horizontal coordinate, increasing rightwards.
         *
         * @return logical horizontal coordinate, increasing rightwards
         */
        public double horizontal() {
            return horizontal;
        }

        /**
         * Returns logical vertical coordinate, increasing downwards.
         *
         * @return logical vertical coordinate, increasing downwards
         */
        public double vertical() {
            return vertical;
        }

        /**
         * Returns event time in milliseconds on the input clock.
         *
         * @return event time in milliseconds on the input clock
         */
        public long timeMillis() {
            return timeMillis;
        }
    }

    /** Holds one immutable, nonempty, ordered path. */
    public static final class Stroke {
        private final List<Point> points;

        Stroke(List<Point> points) {
            this.points = List.copyOf(points);
        }

        /**
         * Returns immutable points in input order.
         *
         * @return immutable points in input order
         */
        public List<Point> points() {
            return points;
        }
    }

    /** Describes one surface and the axis-aligned world mapping of its displayed viewport. */
    public static final class Viewport {
        private final int width;
        private final int height;
        private final double displayScaleX;
        private final double displayScaleY;
        private final double worldX;
        private final double worldY;
        private final double worldPerX;
        private final double worldPerY;

        /**
         * Records viewport geometry and the world mapping at an input event.
         *
         * @param width width in logical pixels
         * @param height height in logical pixels
         * @param displayScaleX horizontal device pixels per logical pixel
         * @param displayScaleY vertical device pixels per logical pixel
         * @param worldX world x at the surface origin
         * @param worldY world y at the surface origin
         * @param worldPerX world units per logical x pixel
         * @param worldPerY world units per logical y pixel
         */
        public Viewport(int width, int height, double displayScaleX, double displayScaleY,
                        double worldX, double worldY, double worldPerX, double worldPerY) {
            this.width = width;
            this.height = height;
            this.displayScaleX = displayScaleX;
            this.displayScaleY = displayScaleY;
            this.worldX = worldX;
            this.worldY = worldY;
            this.worldPerX = worldPerX;
            this.worldPerY = worldPerY;
        }

        boolean isUsable() {
            return width > 0 && height > 0
                    && Double.isFinite(displayScaleX) && displayScaleX > 0
                    && Double.isFinite(displayScaleY) && displayScaleY > 0
                    && Double.isFinite(worldX) && Double.isFinite(worldY)
                    && Double.isFinite(worldPerX) && worldPerX > 0
                    && Double.isFinite(worldPerY) && worldPerY > 0
                    && Double.isFinite(worldX + width * worldPerX)
                    && Double.isFinite(worldY + height * worldPerY);
        }

        boolean sameSurface(Viewport other) {
            return other != null && width == other.width && height == other.height
                    && displayScaleX == other.displayScaleX && displayScaleY == other.displayScaleY;
        }

        /**
         * Returns drawable width in logical pixels.
         *
         * @return drawable width in logical pixels
         */
        public int width() {
            return width;
        }

        /**
         * Returns drawable height in logical pixels.
         *
         * @return drawable height in logical pixels
         */
        public int height() {
            return height;
        }

        /**
         * Returns horizontal device pixels per logical pixel.
         *
         * @return horizontal device pixels per logical pixel
         */
        public double displayScaleX() {
            return displayScaleX;
        }

        /**
         * Returns vertical device pixels per logical pixel.
         *
         * @return vertical device pixels per logical pixel
         */
        public double displayScaleY() {
            return displayScaleY;
        }

        /**
         * Returns world x at the drawing origin.
         *
         * @return world x at the drawing origin
         */
        public double worldX() {
            return worldX;
        }

        /**
         * Returns world y at the drawing origin.
         *
         * @return world y at the drawing origin
         */
        public double worldY() {
            return worldY;
        }

        /**
         * Returns world units per horizontal logical pixel.
         *
         * @return world units per horizontal logical pixel
         */
        public double worldPerX() {
            return worldPerX;
        }

        /**
         * Returns world units per vertical logical pixel.
         *
         * @return world units per vertical logical pixel
         */
        public double worldPerY() {
            return worldPerY;
        }
    }

    /** Gives the extrema of the centreline points over all strokes. */
    public static final class Bounds {
        private final double minX;
        private final double minY;
        private final double maxX;
        private final double maxY;

        Bounds(double minX, double minY, double maxX, double maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }

        /**
         * Returns smallest original x.
         *
         * @return smallest original x
         */
        public double minX() {
            return minX;
        }

        /**
         * Returns smallest original y.
         *
         * @return smallest original y
         */
        public double minY() {
            return minY;
        }

        /**
         * Returns largest original x.
         *
         * @return largest original x
         */
        public double maxX() {
            return maxX;
        }

        /**
         * Returns largest original y.
         *
         * @return largest original y
         */
        public double maxY() {
            return maxY;
        }

        boolean hasMinimumSpan() {
            return Math.max(maxX - minX, maxY - minY) >= MIN_TRACE;
        }

        double centerX() {
            return (minX + maxX) / 2;
        }

        double centerY() {
            return (minY + maxY) / 2;
        }
    }

    /** Gives a fixed world reference point for downstream interpretation. */
    public static final class Aim {
        private final double horizontal;
        private final double vertical;

        Aim(double x, double y) {
            this.horizontal = x;
            this.vertical = y;
        }

        /**
         * Returns world x.
         *
         * @return world x
         */
        public double horizontal() {
            return horizontal;
        }

        /**
         * Returns world y.
         *
         * @return world y
         */
        public double vertical() {
            return vertical;
        }
    }
}
