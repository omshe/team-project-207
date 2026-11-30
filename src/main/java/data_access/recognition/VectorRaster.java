package data_access.recognition;

import java.util.Arrays;

/** Fixed vector-64-v1 centreline fit, eight-sample-wide brush and separable Lanczos resize. */
final class VectorRaster {
    static final int SIZE = 64;
    private static final int AA = 4;
    private static final int HIGH = SIZE * AA;
    private static final int EXTENT = 50;
    private static final double CENTER = (SIZE - 1) / 2.0;
    private static final int[] CAP_RADII = {1, 3, 3, 4, 4, 4, 3, 3, 1};
    private static final int PRECISION = 22;
    private static final int[][] WEIGHTS = weights();

    private VectorRaster() {
    }

    static byte[] render(double[][][] strokes) {
        final double[] bounds = StrokeGeometry.bounds(strokes);
        final double span = Math.max(bounds[2] - bounds[0], bounds[3] - bounds[1]);
        final byte[] high = new byte[HIGH * HIGH];
        if (!(span > 1e-9)) {
            return new byte[SIZE * SIZE];
        }
        final double cx = (bounds[0] + bounds[2]) / 2;
        final double cy = (bounds[1] + bounds[3]) / 2;
        final double scale = EXTENT / span;
        for (double[][] stroke : strokes) {
            int previousX = -1;
            int previousY = -1;
            for (double[] point : stroke) {
                final int x = (int) (((point[0] - cx) * scale + CENTER) * AA);
                final int y = (int) (((point[1] - cy) * scale + CENTER) * AA);
                if (previousX >= 0 && (previousX != x || previousY != y)) {
                    WideLine.paint(high, HIGH, previousX, previousY, x, y);
                }
                for (int row = 0; row < CAP_RADII.length; row++) {
                    final int mid = (y + row - AA) * HIGH + x;
                    Arrays.fill(high, mid - CAP_RADII[row], mid + CAP_RADII[row] + 1, (byte) 255);
                }
                previousX = x;
                previousY = y;
            }
        }
        final byte[] horizontal = new byte[SIZE * HIGH];
        for (int row = 0; row < HIGH; row++) {
            for (int col = 0; col < SIZE; col++) {
                horizontal[row * SIZE + col] = filter(high, row * HIGH, 1, col);
            }
        }
        final byte[] image = new byte[SIZE * SIZE];
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                image[row * SIZE + col] = filter(horizontal, col, SIZE, row);
            }
        }
        return image;
    }

    private static byte filter(byte[] pixels, int start, int stride, int target) {
        int sum = 1 << (PRECISION - 1);
        final int[] kernel = WEIGHTS[target];
        int offset = start + kernel[0] * stride;
        for (int i = 1; i < kernel.length; i++) {
            sum += (pixels[offset] & 255) * kernel[i];
            offset += stride;
        }
        return (byte) Math.max(0, Math.min(255, sum >> PRECISION));
    }

    private static int[][] weights() {
        final int[][] result = new int[SIZE][];
        for (int i = 0; i < SIZE; i++) {
            final double center = (i + 0.5) * AA;
            final int first = Math.max(0, (int) (center - 3 * AA + 0.5));
            final int end = Math.min(HIGH, (int) (center + 3 * AA + 0.5));
            final double[] values = new double[end - first];
            double total = 0;
            for (int j = first; j < end; j++) {
                final double x = (j + 0.5 - center) / AA;
                values[j - first] = sinc(x) * sinc(x / 3);
                total += values[j - first];
            }
            result[i] = new int[values.length + 1];
            result[i][0] = first;
            for (int j = 0; j < values.length; j++) {
                result[i][j + 1] = (int) Math.round(values[j] / total * (1 << PRECISION));
            }
        }
        return result;
    }

    private static double sinc(double value) {
        if (value == 0) {
            return 1;
        }
        return Math.sin(Math.PI * value) / (Math.PI * value);
    }
}
