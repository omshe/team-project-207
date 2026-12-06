package data_access.recognition;

import java.util.Arrays;

/** All-stroke loop-path-v1 diagnostics in original surface space. */
final class StrokeGeometry {
    private StrokeGeometry() {
    }

    static double[] bounds(double[][][] paths) {
        final double[] box = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double[][] path : paths) {
            for (double[] point : path) {
                include(box, point[0], point[1]);
            }
        }
        return box;
    }

    private static void include(double[] box, double x, double y) {
        box[0] = Math.min(box[0], x);
        box[1] = Math.min(box[1], y);
        box[2] = Math.max(box[2], x);
        box[3] = Math.max(box[3], y);
    }

    static double[] features(double[][][] paths) {
        final double[] box = bounds(paths);
        final double diagonal = Math.hypot(box[2] - box[0], box[3] - box[1]);
        if (!(diagonal >= 1e-6) || !Double.isFinite(diagonal)) {
            return new double[] {1, 0, 0};
        }
        final Moments moments = new Moments();
        sample(paths, diagonal, moments::add);
        if (moments.count < 2) {
            return new double[] {1, 0, 0};
        }
        final double angle = Math.atan2(2 * moments.xy, moments.xx - moments.yy) / 2;
        final double cos = Math.cos(angle);
        final double sin = Math.sin(angle);
        final double[] axes = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        sample(paths, diagonal, (x, y) -> include(axes, x * cos + y * sin, y * cos - x * sin));
        final double width = axes[2] - axes[0];
        final double height = axes[3] - axes[1];
        if (Math.min(width, height) < diagonal * 0.05) {
            return new double[] {1, 0, 0};
        }
        final Angles angles = new Angles(moments.count);
        sample(paths, diagonal, (x, y) -> angles.add(
                (2 * (x * cos + y * sin) - axes[2] - axes[0]) / width,
                (2 * (y * cos - x * sin) - axes[3] - axes[1]) / height));
        final double gap = endpointGap(paths, diagonal) / Math.hypot(width, height);
        return new double[] {Math.min(2, gap), angles.coverage(),
            Math.min(1, area(paths) / Math.max(width * height, 1e-9))};
    }

    private static double area(double[][][] paths) {
        double total = 0;
        for (double[][] path : paths) {
            double twiceArea = 0;
            for (int i = 0; i < path.length; i++) {
                final double[] next = path[(i + 1) % path.length];
                twiceArea += path[i][0] * next[1] - path[i][1] * next[0];
            }
            total += Math.abs(twiceArea) / 2;
        }
        return total;
    }

    private static double endpointGap(double[][][] paths, double diagonal) {
        if (paths.length > 4) {
            return diagonal;
        }
        final double[][] ends = new double[2 * paths.length][];
        for (int i = 0; i < paths.length; i++) {
            ends[2 * i] = paths[i][0];
            ends[2 * i + 1] = paths[i][paths[i].length - 1];
        }
        return pair(ends, (1 << ends.length) - 1);
    }

    private static double pair(double[][] ends, int remaining) {
        if (remaining == 0) {
            return 0;
        }
        final int a = Integer.numberOfTrailingZeros(remaining);
        final int rest = remaining ^ (1 << a);
        double best = Double.POSITIVE_INFINITY;
        for (int i = a + 1; i < ends.length; i++) {
            if ((rest & (1 << i)) != 0) {
                final double distance = Math.hypot(ends[a][0] - ends[i][0],
                        ends[a][1] - ends[i][1]);
                best = Math.min(best, Math.max(distance, pair(ends, rest ^ (1 << i))));
            }
        }
        return best;
    }

    private static void sample(double[][][] paths, double diagonal, Sample sink) {
        for (double[][] path : paths) {
            for (int i = 1; i < path.length; i++) {
                final double[] start = path[i - 1];
                final double dx = path[i][0] - start[0];
                final double dy = path[i][1] - start[1];
                if (dx == 0 && dy == 0) {
                    continue;
                }
                final int count = Math.max(2,
                        Math.min(128, (int) (Math.hypot(dx, dy) / diagonal * 160) + 1));
                for (int j = 0; j < count; j++) {
                    final double t = (double) j / (count - 1);
                    sink.add(start[0] + t * dx, start[1] + t * dy);
                }
            }
        }
    }

    private interface Sample {
        void add(double x, double y);
    }

    private static final class Moments {
        private int count;
        private double meanX;
        private double meanY;
        private double xx;
        private double yy;
        private double xy;

        void add(double x, double y) {
            count++;
            final double dx = x - meanX;
            final double dy = y - meanY;
            meanX += dx / count;
            meanY += dy / count;
            xx += dx * (x - meanX);
            yy += dy * (y - meanY);
            xy += dx * (y - meanY);
        }
    }

    private static final class Angles {
        private final double[] values;
        private int count;

        Angles(int size) {
            values = new double[size];
        }

        void add(double x, double y) {
            values[count++] = Math.atan2(y, x);
        }

        double coverage() {
            Arrays.sort(values);
            final double turn = 2 * Math.PI;
            double largest = turn + values[0] - values[count - 1];
            for (int i = 1; i < count; i++) {
                largest = Math.max(largest, values[i] - values[i - 1]);
            }
            return 1 - largest / turn;
        }
    }
}
