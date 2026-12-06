package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;

/**
 * A small piece of pixel art written as rows of characters, one character per pixel: each
 * character names a colour in a palette, and {@code '.'} leaves the pixel clear. It is painted
 * once and drawn scaled up by a whole number, so it stays crisp like the sprites around it.
 */
final class PixelIcon {
    /** The character for a clear pixel. */
    static final char CLEAR = '.';

    private final BufferedImage image;

    /**
     * Paints an icon.
     *
     * @param rows    the icon top to bottom, every row the same length; at least one row
     * @param palette the colour of every character used other than {@link #CLEAR}
     * @throws IllegalArgumentException if the rows are empty or uneven, or a character has no
     *                                  colour
     */
    PixelIcon(String[] rows, Map<Character, Color> palette) {
        if (rows.length == 0 || rows[0].isEmpty()) {
            throw new IllegalArgumentException("An icon needs at least one pixel");
        }
        image = new BufferedImage(rows[0].length(), rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            if (rows[y].length() != rows[0].length()) {
                throw new IllegalArgumentException("Icon row " + y + " is not "
                        + rows[0].length() + " pixels long");
            }
            for (int x = 0; x < rows[y].length(); x++) {
                char pixel = rows[y].charAt(x);
                if (pixel == CLEAR) {
                    continue;
                }
                Color color = palette.get(pixel);
                if (color == null) {
                    throw new IllegalArgumentException("No colour for '" + pixel + "'");
                }
                image.setRGB(x, y, color.getRGB());
            }
        }
    }

    /**
     * Returns the icon's width.
     *
     * @return width in icon pixels
     */
    int width() {
        return image.getWidth();
    }

    /**
     * Returns the icon's height.
     *
     * @return height in icon pixels
     */
    int height() {
        return image.getHeight();
    }

    /**
     * Returns the colour of one pixel, for checking the art.
     *
     * @param x column, from 0
     * @param y row, from 0
     * @return the pixel's colour as ARGB; 0 for a clear pixel
     */
    int argbAt(int x, int y) {
        return image.getRGB(x, y);
    }

    /**
     * Draws the icon scaled up, its top-left corner at a point.
     *
     * @param graphics where to draw
     * @param left     the icon's left edge on screen
     * @param top      the icon's top edge on screen
     * @param scale    screen pixels per icon pixel; at least 1
     */
    void draw(Graphics2D graphics, int left, int top, int scale) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(image, left, top, image.getWidth() * scale,
                image.getHeight() * scale, null);
    }
}
