package view;

import interface_adapter.drawing.DrawingImageHandoffAdapter.RasterInput;
import interface_adapter.drawing.DrawingImageHandoffAdapter.Rasterizer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;

/** Renders only the original source paths, on an isolated raster owned by the worker. */
public final class CleanDrawingRasterizer implements Rasterizer {
    private static final int SUPERSAMPLE = 4;
    private static final int SAMPLE_COUNT = SUPERSAMPLE * SUPERSAMPLE;
    private static final float PEN_WIDTH = 3;
    private static final double RADIUS = PEN_WIDTH / 2.0;
    private static final int UNSIGNED_MASK = 255;

    /** Creates a stateless clean source renderer. */
    public CleanDrawingRasterizer() {
    }

    @Override
    public byte[] render(RasterInput input) {
        final int highWidth = Math.multiplyExact(input.width(), SUPERSAMPLE);
        final int highHeight = Math.multiplyExact(input.height(), SUPERSAMPLE);
        final BufferedImage high = new BufferedImage(highWidth, highHeight,
                BufferedImage.TYPE_BYTE_GRAY);
        final Graphics2D ink = high.createGraphics();
        try {
            ink.setColor(Color.WHITE);
            ink.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            ink.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            ink.scale(SUPERSAMPLE, SUPERSAMPLE);
            ink.setStroke(new BasicStroke(PEN_WIDTH, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            for (int stroke = 0; stroke < input.strokeCount(); stroke++) {
                drawStroke(ink, input, stroke);
            }
        } finally {
            ink.dispose();
        }
        final DataBufferByte buffer = (DataBufferByte) high.getRaster().getDataBuffer();
        return average(buffer.getData(), input.width(), input.height(), highWidth);
    }

    private static void drawStroke(Graphics2D ink, RasterInput input, int stroke) {
        final double firstX = input.horizontal(stroke, 0);
        final double firstY = input.vertical(stroke, 0);
        final Path2D path = new Path2D.Double();
        path.moveTo(firstX, firstY);
        boolean spans = false;
        for (int point = 1; point < input.pointCount(stroke); point++) {
            final double x = input.horizontal(stroke, point);
            final double y = input.vertical(stroke, point);
            spans |= x != firstX || y != firstY;
            path.lineTo(x, y);
        }
        if (spans) {
            ink.draw(path);
        } else {
            ink.fill(new Ellipse2D.Double(firstX - RADIUS, firstY - RADIUS,
                    PEN_WIDTH, PEN_WIDTH));
        }
    }

    private static byte[] average(byte[] high, int width, int height, int highWidth) {
        final byte[] result = new byte[Math.multiplyExact(width, height)];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int sum = 0;
                final int start = y * SUPERSAMPLE * highWidth + x * SUPERSAMPLE;
                for (int dy = 0; dy < SUPERSAMPLE; dy++) {
                    for (int dx = 0; dx < SUPERSAMPLE; dx++) {
                        sum += high[start + dy * highWidth + dx] & UNSIGNED_MASK;
                    }
                }
                result[y * width + x] = (byte) ((sum + SAMPLE_COUNT / 2) / SAMPLE_COUNT);
            }
        }
        return result;
    }
}
