package data_access.recognition;

import java.util.Arrays;

/** Integer scan conversion of the fixed supersampled pen, adapted from Pillow Draw.c. */
final class WideLine {
    private WideLine() {
    }

    static void paint(byte[] image, int stride, int x0, int y0, int x1, int y1) {
        final int dx = x1 - x0;
        final int dy = y1 - y0;
        final double length = Math.hypot(dx, dy);
        final int left = roundDown(3 / length * dy);
        final int right = roundDown(4 / length * dy);
        final int top = roundDown(3 / length * dx);
        final int bottom = roundDown(4 / length * dx);
        final int[] xs = {x0 - left, x1 - left, x1 + right, x0 + right};
        final int[] ys = {y0 + bottom, y1 + bottom, y1 - top, y0 - top};
        final Edge[] edges = new Edge[4];
        int count = 0;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < 4; i++) {
            final int next = (i + 1) % 4;
            low = Math.min(low, ys[i]);
            high = Math.max(high, ys[i]);
            if (ys[i] == ys[next]) {
                fill(image, ys[i] * stride, Math.min(xs[i], xs[next]), Math.max(xs[i], xs[next]));
            } else {
                edges[count++] = new Edge(xs[i], ys[i], xs[next], ys[next]);
            }
        }
        final float[] crossings = new float[8];
        for (int row = low; row <= high; row++) {
            int used = 0;
            for (int i = 0; i < count; i++) {
                final Edge edge = edges[i];
                if (row >= edge.low && row <= edge.high) {
                    crossings[used++] = edge.at(row);
                    if (row == edge.high && row < high) {
                        crossings[used++] = edge.at(row);
                    } else if (edge.endpoint(row) && edge.slope != 0) {
                        crossings[used - 1] = corner(edges, i, row);
                    }
                }
            }
            Arrays.sort(crossings, 0, used);
            for (int i = 1; i < used; i += 2) {
                fill(image, row * stride, Math.round(crossings[i - 1]), roundDown(crossings[i]));
            }
        }
    }

    private static float corner(Edge[] edges, int index, int row) {
        final Edge edge = edges[index];
        final float x = edge.at(row);
        final int adjacent = row == edge.high ? row - 1 : row + 1;
        for (int i = 0; i < index; i++) {
            final Edge other = edges[i];
            if (other.endpoint(row) && other.slope != 0
                    && Math.round(other.at(row)) == Math.round(x)
                    && adjacent >= other.low && adjacent <= other.high) {
                final float max = Math.max(edge.at(adjacent), other.at(adjacent));
                final float min = Math.min(edge.at(adjacent), other.at(adjacent));
                if (x > max + 1) {
                    return Math.round(max) + 1;
                }
                if (x < min - 1) {
                    return Math.round(min) - 1;
                }
                break;
            }
        }
        return x;
    }

    private static void fill(byte[] image, int start, int first, int last) {
        if (first <= last) {
            Arrays.fill(image, start + first, start + last + 1, (byte) 255);
        }
    }

    private static int roundDown(double value) {
        return (int) Math.copySign(Math.ceil(Math.abs(value) - 0.5), value);
    }

    private static final class Edge {
        private final int startX;
        private final int startY;
        private final int low;
        private final int high;
        private final float slope;

        Edge(int x0, int y0, int x1, int y1) {
            startX = x0;
            startY = y0;
            low = Math.min(y0, y1);
            high = Math.max(y0, y1);
            slope = (float) (x1 - x0) / (y1 - y0);
        }

        float at(int row) {
            return (row - startY) * slope + startX;
        }

        boolean endpoint(int row) {
            return row == low || row == high;
        }
    }
}
