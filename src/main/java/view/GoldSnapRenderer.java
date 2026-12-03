package view;

import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Random;

/** Draws Gold Snap's angular gold-white chain, amber glow and cosmetic splinters. */
public final class GoldSnapRenderer implements SpellPathRenderer {
    private static final double[] FADE = {1, 1, 1, .95, .78, .56, .34, .12};
    private static final double[] FRACTIONS = {0, .13, .27, .40, .55, .68, .82, .93, 1};
    private static final int[] WIDTHS = {19, 11, 6, 2};
    private static final Color[] COLORS = {new Color(255, 142, 32), new Color(255, 177, 58),
        new Color(255, 212, 91), new Color(255, 255, 226)};
    private static final double[] STRENGTHS = {.17, .43, 1, 1};
    private static final int MAX_ALPHA = 255;
    private static final long SEED = 62043;
    private static final int FRAME_SEED = 101;
    private static final int SEGMENT_SEED = 73;
    private static final double MIN_OFFSET = 5;
    private static final double OFFSET_SPREAD = 10;
    private static final double FRAME_ANGLE = .6;
    private static final double NODE_ANGLE = 1.7;
    private static final int MIN_SPARK_LENGTH = 7;
    private static final int SPARK_STEPS = 4;
    private static final int SPARK_SPACING = 2;
    private static final double SPARK_ALPHA = .83;

    /** {@inheritDoc} */
    @Override
    public int getFrameCount() {
        return FADE.length;
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if frame is negative or is at least
     *     {@link #getFrameCount()}
     */
    @Override
    public void draw(Graphics2D graphics, SpellPathDisplayData path, int frame) {
        if (frame < 0 || frame >= FADE.length) {
            throw new IllegalArgumentException("Invalid Gold Snap pose");
        }
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            List<SpellPathDisplayData.Point> points = path.getPoints();
            for (int segment = 0; segment < points.size() - 1; segment++) {
                drawSegment(copy, points.get(segment), points.get(segment + 1), frame, segment);
            }
        } finally {
            copy.dispose();
        }
    }

    private static void drawSegment(Graphics2D graphics, SpellPathDisplayData.Point start,
                                    SpellPathDisplayData.Point end, int frame, int segment) {
        Random random = new Random(SEED + frame * FRAME_SEED + segment * SEGMENT_SEED);
        double dx = end.getX() - start.getX();
        double dy = end.getY() - start.getY();
        double length = Math.hypot(dx, dy);
        double normalX = 0;
        double normalY = 0;
        if (length > 0) {
            normalX = -dy / length;
            normalY = dx / length;
        }
        int[] xs = new int[FRACTIONS.length];
        int[] ys = new int[FRACTIONS.length];
        Path2D bolt = new Path2D.Double();
        for (int i = 0; i < FRACTIONS.length; i++) {
            double offset = 0;
            if (i > 0 && i < FRACTIONS.length - 1) {
                offset = MIN_OFFSET + random.nextDouble() * OFFSET_SPREAD;
                if ((i + frame) % 2 != 0) {
                    offset = -offset;
                }
            }
            xs[i] = (int) Math.round(start.getX() + dx * FRACTIONS[i] + normalX * offset);
            ys[i] = (int) Math.round(start.getY() + dy * FRACTIONS[i] + normalY * offset);
            if (i == 0) {
                bolt.moveTo(xs[i], ys[i]);
            } else {
                bolt.lineTo(xs[i], ys[i]);
            }
        }
        for (int layer = 0; layer < WIDTHS.length; layer++) {
            graphics.setColor(withAlpha(COLORS[layer], FADE[frame] * STRENGTHS[layer]));
            graphics.setStroke(new BasicStroke(WIDTHS[layer], BasicStroke.CAP_SQUARE,
                    BasicStroke.JOIN_BEVEL));
            graphics.draw(bolt);
        }
        graphics.setStroke(new BasicStroke(SPARK_SPACING));
        for (int i = SPARK_SPACING; i < FRACTIONS.length - 1; i += SPARK_SPACING) {
            double angle = frame * FRAME_ANGLE + i * NODE_ANGLE + segment;
            double sparkLength = MIN_SPARK_LENGTH + (frame + i) % SPARK_STEPS * SPARK_SPACING;
            int tipX = (int) Math.round(xs[i] + Math.cos(angle) * sparkLength);
            int tipY = (int) Math.round(ys[i] + Math.sin(angle) * sparkLength);
            graphics.setColor(withAlpha(new Color(255, 236, 158), FADE[frame] * SPARK_ALPHA));
            graphics.drawLine(xs[i], ys[i], tipX, tipY);
            graphics.setColor(withAlpha(new Color(255, 181, 56), FADE[frame]));
            graphics.fillRect(tipX - 1, tipY - 1, SPARK_SPACING + 1, SPARK_SPACING + 1);
        }
    }

    private static Color withAlpha(Color color, double strength) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                (int) Math.round(MAX_ALPHA * strength));
    }
}
