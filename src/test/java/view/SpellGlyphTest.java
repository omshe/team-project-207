package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that each spell's shape fits its box and is traced only around that box. */
class SpellGlyphTest {
    private static final double EPSILON = 0.000_001;
    private static final int STAR_POINTS = 5;
    /** Room for the most coordinates one path segment can report. */
    private static final int COORDS = 6;
    private static final int IMAGE = 120;
    private static final int BOX_LEFT = 30;
    private static final int BOX_SIZE = 60;
    /** Half the widest ink stroke, plus a pixel of smoothing. */
    private static final int INK_REACH = 6;

    private final List<Shape> glyphs = List.of(SpellGlyph.circle(), SpellGlyph.diamond(),
            SpellGlyph.zigzag(), SpellGlyph.star());

    @Test
    void everyShapeFitsTheUnitBoxAndSpansItsWidth() {
        for (Shape glyph : glyphs) {
            Rectangle2D bounds = glyph.getBounds2D();

            assertTrue(bounds.getMinX() >= -EPSILON && bounds.getMaxX() <= 1 + EPSILON);
            assertTrue(bounds.getMinY() >= -EPSILON && bounds.getMaxY() <= 1 + EPSILON);
            assertTrue(bounds.getWidth() > 0.5 && bounds.getHeight() > 0.3);
        }
    }

    @Test
    void theDiamondIsTallerThanItIsWide() {
        Rectangle2D bounds = SpellGlyph.diamond().getBounds2D();

        assertEquals(1, bounds.getHeight(), EPSILON);
        assertTrue(bounds.getWidth() < bounds.getHeight());
    }

    @Test
    void theStarIsFiveStrokesThatEachCrossTheStrokesNotBesideThem() {
        List<Line2D> strokes = strokes(SpellGlyph.star());

        assertEquals(STAR_POINTS, strokes.size());
        for (int first = 0; first < strokes.size(); first++) {
            for (int second = first + 2; second < strokes.size(); second++) {
                if (first == 0 && second == strokes.size() - 1) {
                    continue;
                }
                assertTrue(strokes.get(first).intersectsLine(strokes.get(second)),
                        "stroke " + first + " crosses stroke " + second);
            }
        }
    }

    @Test
    void inkStaysAroundTheBox() {
        for (Shape glyph : glyphs) {
            BufferedImage image = new BufferedImage(IMAGE, IMAGE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            SpellGlyph.draw(graphics, glyph, BOX_LEFT, BOX_LEFT, BOX_SIZE);
            graphics.dispose();

            int inked = 0;
            for (int y = 0; y < IMAGE; y++) {
                for (int x = 0; x < IMAGE; x++) {
                    if ((image.getRGB(x, y) >>> 24) == 0) {
                        continue;
                    }
                    inked++;
                    assertTrue(x >= BOX_LEFT - INK_REACH && x < BOX_LEFT + BOX_SIZE + INK_REACH);
                    assertTrue(y >= BOX_LEFT - INK_REACH && y < BOX_LEFT + BOX_SIZE + INK_REACH);
                }
            }
            assertTrue(inked > 0, "the shape is traced");
        }
    }

    /** Lists a closed outline's straight strokes, the closing stroke last. */
    private static List<Line2D> strokes(Shape outline) {
        List<Point2D> corners = new ArrayList<>();
        double[] coords = new double[COORDS];
        for (PathIterator path = outline.getPathIterator(null); !path.isDone(); path.next()) {
            if (path.currentSegment(coords) != PathIterator.SEG_CLOSE) {
                corners.add(new Point2D.Double(coords[0], coords[1]));
            }
        }
        List<Line2D> strokes = new ArrayList<>();
        for (int index = 0; index < corners.size(); index++) {
            strokes.add(new Line2D.Double(corners.get(index),
                    corners.get((index + 1) % corners.size())));
        }
        return strokes;
    }
}
