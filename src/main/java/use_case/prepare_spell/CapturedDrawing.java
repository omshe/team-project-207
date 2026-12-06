package use_case.prepare_spell;

import java.util.Objects;

/** Completed capture handoff with original paths and a separate clean source image. */
public final class CapturedDrawing {
    /** Receives completed drawings in FIFO order on the single delivery worker. */
    @FunctionalInterface
    public interface Consumer {
        /**
         * Accepts one immutable drawing for recording or downstream processing.
         *
         * @param drawing completed capture
         */
        void accept(CapturedDrawing drawing);
    }

    private final DrawingSubmission submission;
    private final CleanImage cleanImage;

    /**
     * Pairs a submission with its full-surface image.
     *
     * @param submission original paths and frozen aim
     * @param cleanImage corresponding grayscale capture
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the dimensions differ from the capture
     */
    public CapturedDrawing(DrawingSubmission submission, CleanImage cleanImage) {
        this.submission = Objects.requireNonNull(submission);
        this.cleanImage = Objects.requireNonNull(cleanImage);
        if (submission.viewport().width() != cleanImage.width()
                || submission.viewport().height() != cleanImage.height()) {
            throw new IllegalArgumentException("Clean image must match the drawing surface");
        }
    }

    /**
     * Returns original paths, bounds, viewport metadata and frozen aim.
     *
     * @return original paths, bounds, viewport metadata and frozen aim
     */
    public DrawingSubmission submission() {
        return submission;
    }

    /**
     * Returns immutable clean source image, separate from model preprocessing.
     *
     * @return immutable clean source image, separate from model preprocessing
     */
    public CleanImage cleanImage() {
        return cleanImage;
    }

    /** Stores clean-capture/1 row-major unsigned grayscale pixels. */
    public static final class CleanImage {
        /** Contract identifier for the source image. */
        public static final String FORMAT = "clean-capture/1";

        private final int width;
        private final int height;
        private final byte[] grayscale;

        /**
         * Copies a full-surface grayscale raster.
         *
         * @param width source width in logical pixels
         * @param height source height in logical pixels
         * @param grayscale samples in top-to-bottom rows, black 0 and white 255
         * @throws NullPointerException if grayscale is null
         * @throws IllegalArgumentException for nonpositive dimensions or a mismatched size
         */
        public CleanImage(int width, int height, byte[] grayscale) {
            Objects.requireNonNull(grayscale);
            if (width <= 0 || height <= 0 || (long) width * height != grayscale.length) {
                throw new IllegalArgumentException("Invalid clean image dimensions");
            }
            this.width = width;
            this.height = height;
            this.grayscale = grayscale.clone();
        }

        /**
         * Returns width in logical pixels.
         *
         * @return width in logical pixels
         */
        public int width() {
            return width;
        }

        /**
         * Returns height in logical pixels.
         *
         * @return height in logical pixels
         */
        public int height() {
            return height;
        }

        /**
         * Returns a defensive copy of the unsigned grayscale samples.
         *
         * @return a defensive copy of the unsigned grayscale samples
         */
        public byte[] grayscale() {
            return grayscale.clone();
        }
    }
}
