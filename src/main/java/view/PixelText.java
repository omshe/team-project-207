package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws pixel-font text the way the title screen letters it: crisp, with no smoothing, and with
 * an optional solid outline that steps out in whole pixels so it keeps the font's blocky look.
 */
final class PixelText {
    private PixelText() {
    }

    /**
     * Returns how wide a line of text is.
     *
     * @param graphics any graphics context, used only for its font measurements
     * @param font     the font the text will be drawn in
     * @param text     the text
     * @return the advance width in pixels; 0 for empty text
     */
    static int width(Graphics2D graphics, Font font, String text) {
        return graphics.getFontMetrics(font).stringWidth(text);
    }

    /**
     * Returns the outline of a line of text as a shape, ready to fill or clip with.
     *
     * @param graphics any graphics context, used only for its font measurements
     * @param font     the font
     * @param text     the text
     * @param x        left edge of the first letter
     * @param baseline y of the baseline
     * @return the text's outline in the given position
     */
    static Shape shape(Graphics2D graphics, Font font, String text, int x, int baseline) {
        return font.createGlyphVector(graphics.getFontRenderContext(), text).getOutline(x,
                baseline);
    }

    /**
     * Draws a line of text centred on a point, outlined if an outline colour is given.
     *
     * @param graphics  where to draw; its rendering hints are restored afterwards
     * @param font      the font
     * @param text      the text
     * @param centerX   x the text is centred on
     * @param baseline  y of the baseline
     * @param fill      the letters' colour
     * @param outline   the outline's colour, or {@code null} for no outline
     * @param thickness how many pixels the outline reaches out; ignored without an outline
     */
    static void drawCentered(Graphics2D graphics, Font font, String text, int centerX,
                             int baseline, Color fill, Color outline, int thickness) {
        int x = centerX - width(graphics, font, text) / 2;
        draw(graphics, font, text, x, baseline, fill, outline, thickness);
    }

    /**
     * Draws a line of text, outlined if an outline colour is given.
     *
     * @param graphics  where to draw; its rendering hints are restored afterwards
     * @param font      the font
     * @param text      the text
     * @param x         left edge of the first letter
     * @param baseline  y of the baseline
     * @param fill      the letters' colour
     * @param outline   the outline's colour, or {@code null} for no outline
     * @param thickness how many pixels the outline reaches out; ignored without an outline
     */
    static void draw(Graphics2D graphics, Font font, String text, int x, int baseline,
                     Color fill, Color outline, int thickness) {
        final Object antialiasing = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF);
        Shape letters = shape(graphics, font, text, x, baseline);
        if (outline != null) {
            fillOutline(graphics, letters, outline, thickness);
        }
        graphics.setColor(fill);
        graphics.fill(letters);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
    }

    /**
     * Fills a shape's outline: the shape moved one step in each of the eight directions.
     *
     * @param graphics  where to draw
     * @param letters   the shape to outline
     * @param outline   the outline's colour
     * @param thickness how many pixels each step moves
     */
    static void fillOutline(Graphics2D graphics, Shape letters, Color outline, int thickness) {
        graphics.setColor(outline);
        for (int dx = -thickness; dx <= thickness; dx += thickness) {
            for (int dy = -thickness; dy <= thickness; dy += thickness) {
                if (dx != 0 || dy != 0) {
                    graphics.fill(AffineTransform.getTranslateInstance(dx, dy)
                            .createTransformedShape(letters));
                }
            }
        }
    }

    /**
     * Breaks text into lines no wider than a limit, breaking only between words. A single word
     * wider than the limit gets a line of its own.
     *
     * @param metrics  measurements of the font the text will be drawn in
     * @param text     the text; may be empty
     * @param maxWidth the widest a line may be, in pixels
     * @return the lines in order; empty for blank text
     */
    static List<String> wrap(FontMetrics metrics, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            String candidate = word;
            if (line.length() > 0) {
                candidate = line + " " + word;
            }
            if (line.length() > 0 && metrics.stringWidth(candidate) > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
