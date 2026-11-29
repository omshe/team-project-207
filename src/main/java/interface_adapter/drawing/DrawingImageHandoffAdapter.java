package interface_adapter.drawing;

import java.util.List;
import java.util.Objects;
import use_case.prepare_spell.CapturedDrawing;
import use_case.prepare_spell.CapturedDrawing.CleanImage;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.DrawingSubmission.Stroke;

/** Adapts an immutable submission into clean raster input and delivers the assembled result. */
public final class DrawingImageHandoffAdapter {
    /** Produces a source-space grayscale mask from original paths. */
    @FunctionalInterface
    public interface Rasterizer {
        /**
         * Renders one full-surface clean-capture/1 raster.
         *
         * @param input immutable source geometry with no UI or camera imagery
         * @return row-major unsigned grayscale pixels
         */
        byte[] render(RasterInput input);
    }

    /** Exposes stroke coordinates without requiring the renderer to import use-case types. */
    public static final class RasterInput {
        private final List<Stroke> strokes;
        private final int width;
        private final int height;

        RasterInput(DrawingSubmission submission) {
            strokes = submission.strokes();
            width = submission.viewport().width();
            height = submission.viewport().height();
        }

        /**
         * Returns width of the unmodified source surface.
         *
         * @return width of the unmodified source surface
         */
        public int width() {
            return width;
        }

        /**
         * Returns height of the unmodified source surface.
         *
         * @return height of the unmodified source surface
         */
        public int height() {
            return height;
        }

        /**
         * Returns number of physically separate pen-down paths.
         *
         * @return number of physically separate pen-down paths
         */
        public int strokeCount() {
            return strokes.size();
        }

        /**
         * Reads the number of samples in an original stroke.
         *
         * @param stroke stroke index
         * @return point count
         * @throws IndexOutOfBoundsException if the stroke index is invalid
         */
        public int pointCount(int stroke) {
            return strokes.get(stroke).points().size();
        }

        /**
         * Reads a sample's horizontal logical coordinate.
         *
         * @param stroke stroke index
         * @param point point index within that stroke
         * @return logical x
         * @throws IndexOutOfBoundsException for invalid indices
         */
        public double horizontal(int stroke, int point) {
            return strokes.get(stroke).points().get(point).horizontal();
        }

        /**
         * Reads a sample's vertical logical coordinate.
         *
         * @param stroke stroke index
         * @param point point index within that stroke
         * @return logical y
         * @throws IndexOutOfBoundsException for invalid indices
         */
        public double vertical(int stroke, int point) {
            return strokes.get(stroke).points().get(point).vertical();
        }
    }

    private final Rasterizer rasterizer;

    /**
     * Supplies the clean source renderer.
     *
     * @param rasterizer implementation of the clean source rendering contract
     * @throws NullPointerException if rasterizer is null
     */
    public DrawingImageHandoffAdapter(Rasterizer rasterizer) {
        this.rasterizer = Objects.requireNonNull(rasterizer);
    }

    /**
     * Renders a clean source image while preserving the untouched submission beside it.
     *
     * @param submission immutable completed gesture
     * @return assembled handoff for a downstream consumer
     */
    public CapturedDrawing prepare(DrawingSubmission submission) {
        final RasterInput input = new RasterInput(submission);
        final byte[] pixels = rasterizer.render(input);
        return new CapturedDrawing(submission, new CleanImage(input.width(), input.height(),
                pixels));
    }
}
