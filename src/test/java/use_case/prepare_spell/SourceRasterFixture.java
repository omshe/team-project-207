package use_case.prepare_spell;

import java.util.ArrayList;
import java.util.List;
import use_case.prepare_spell.DrawingSubmission.Bounds;
import use_case.prepare_spell.DrawingSubmission.Point;
import use_case.prepare_spell.DrawingSubmission.Stroke;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Builds original source paths for raster parity independently of gameplay controls. */
public final class SourceRasterFixture {
    private SourceRasterFixture() {
    }

    /**
     * Builds a HiDPI submission from the supplied nonempty paths in logical pixels.
     *
     * @param width logical surface width
     * @param height logical surface height
     * @param paths ordered strokes of x/y pairs
     * @return an original drawing that preserves every pen-up gap
     */
    public static DrawingSubmission drawing(int width, int height, List<double[][]> paths) {
        List<Stroke> strokes = new ArrayList<>();
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        long when = 0;
        for (double[][] path : paths) {
            List<Point> points = new ArrayList<>();
            for (double[] xy : path) {
                points.add(new Point(xy[0], xy[1], when++));
                minX = Math.min(minX, xy[0]);
                minY = Math.min(minY, xy[1]);
                maxX = Math.max(maxX, xy[0]);
                maxY = Math.max(maxY, xy[1]);
            }
            strokes.add(new Stroke(points));
        }
        return new DrawingSubmission(1, 1, strokes, new Viewport(width, height, 2, 2, 15, 25, 1, 1),
                new Bounds(minX, minY, maxX, maxY));
    }
}
