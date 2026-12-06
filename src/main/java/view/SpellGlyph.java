package view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The shapes the player draws to cast each spell, as the tutorial shows them: each one fits a
 * 1 x 1 box and is traced in the arena's wand ink, a violet halo around a white core.
 */
final class SpellGlyph {
    /** The ink's strokes, outermost first: colours, widths and opacities. */
    private static final Color[] INKS = {DrawingLayer.VIOLET, DrawingLayer.LAVENDER,
        DrawingLayer.ICE_BLUE, DrawingLayer.WHITE_INK};
    private static final float[] WIDTHS = {10f, 6f, 4f, 2f};
    private static final float[] OPACITIES = {0.25f, 0.4f, 0.6f, 0.95f};

    private static final double HALF = 0.5;
    /** The tall diamond's half-width; the recognizer learned diamonds taller than wide. */
    private static final double DIAMOND_HALF_WIDTH = 0.34;
    private static final double[][] ZIGZAG = {
        {0, 0.7}, {0.2, 0.3}, {0.4, 0.7}, {0.6, 0.3}, {0.8, 0.7}, {1, 0.3},
    };
    private static final int STAR_POINTS = 5;
    /** The pen skips this many points each stroke, so the star's lines cross. */
    private static final int STAR_STEP = 2;
    /** Moves the star down a little, so its points sit evenly in the box. */
    private static final double STAR_DROP = 0.05;

    private SpellGlyph() {
    }

    /**
     * Returns the circle drawn for Fireball.
     *
     * @return a circle filling the 1 x 1 box
     */
    static Shape circle() {
        return new Ellipse2D.Double(0, 0, 1, 1);
    }

    /**
     * Returns the diamond drawn for Crystal Burst.
     *
     * @return a tall diamond touching the top and bottom of the 1 x 1 box
     */
    static Shape diamond() {
        Path2D path = new Path2D.Double();
        path.moveTo(HALF, 0);
        path.lineTo(HALF + DIAMOND_HALF_WIDTH, HALF);
        path.lineTo(HALF, 1);
        path.lineTo(HALF - DIAMOND_HALF_WIDTH, HALF);
        path.closePath();
        return path;
    }

    /**
     * Returns the zigzag drawn for Chain Lightning.
     *
     * @return five strokes going up and down across the 1 x 1 box
     */
    static Shape zigzag() {
        Path2D path = new Path2D.Double();
        path.moveTo(ZIGZAG[0][0], ZIGZAG[0][1]);
        for (int index = 1; index < ZIGZAG.length; index++) {
            path.lineTo(ZIGZAG[index][0], ZIGZAG[index][1]);
        }
        return path;
    }

    /**
     * Returns the star drawn for Meteor Shower.
     *
     * @return a five-pointed star with one point up, drawn in one stroke from point to point
     *     so its lines cross, inside the 1 x 1 box
     */
    static Shape star() {
        Path2D path = new Path2D.Double();
        for (int stroke = 0; stroke < STAR_POINTS; stroke++) {
            int point = stroke * STAR_STEP % STAR_POINTS;
            double angle = -Math.PI / 2 + 2 * Math.PI * point / STAR_POINTS;
            double x = HALF + Math.cos(angle) * HALF;
            double y = HALF + STAR_DROP + Math.sin(angle) * HALF;
            if (stroke == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    /**
     * Traces a shape in wand ink, scaled into a square box.
     *
     * @param graphics where to draw; its settings are left as they were
     * @param glyph    a shape inside the 1 x 1 box, such as {@link #circle()}
     * @param left     the box's left edge on screen
     * @param top      the box's top edge on screen
     * @param size     the box's width and height, in screen pixels
     */
    static void draw(Graphics2D graphics, Shape glyph, double left, double top, double size) {
        AffineTransform place = AffineTransform.getTranslateInstance(left, top);
        place.scale(size, size);
        Shape placed = place.createTransformedShape(glyph);
        Graphics2D ink = (Graphics2D) graphics.create();
        try {
            ink.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            for (int layer = 0; layer < INKS.length; layer++) {
                ink.setComposite(AlphaComposite.SrcOver.derive(OPACITIES[layer]));
                ink.setColor(INKS[layer]);
                ink.setStroke(new BasicStroke(WIDTHS[layer], BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                ink.draw(placed);
            }
        } finally {
            ink.dispose();
        }
    }
}
