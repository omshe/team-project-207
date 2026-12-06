package view;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * The stone-framed box used by the menus' question prompt and the death screen's results: a
 * dark edge with notched corners, a stone border lit along its top and left, and a dark fill.
 */
final class StoneFrame {
    private static final int BORDER = 4;
    private static final int BEVEL = 2;
    private static final int NOTCH = 4;
    private static final Color DARK = new Color(16, 8, 26);
    private static final Color STONE = new Color(92, 84, 124);
    private static final Color LIGHT = new Color(150, 140, 190);

    /** The usual fill: a deep violet, almost opaque. */
    static final Color FILL = new Color(34, 24, 54, 245);
    /** How far the fill sits inside the box's outer edge, in pixels. */
    static final int INSET = BEVEL + BORDER;

    private StoneFrame() {
    }

    /**
     * Draws the frame and fills its inside.
     *
     * @param g2     where to draw
     * @param left   the box's left edge
     * @param top    the box's top edge
     * @param width  the box's width; at least {@code 2 * (INSET + NOTCH)}
     * @param height the box's height; at least {@code 2 * (INSET + NOTCH)}
     * @param fill   the colour inside the border
     */
    static void draw(Graphics2D g2, int left, int top, int width, int height, Color fill) {
        g2.setColor(DARK);
        g2.fillRect(left + NOTCH, top, width - NOTCH * 2, height);
        g2.fillRect(left, top + NOTCH, width, height - NOTCH * 2);
        g2.setColor(STONE);
        int inset = BEVEL;
        g2.fillRect(left + inset + NOTCH, top + inset, width - (inset + NOTCH) * 2,
                height - inset * 2);
        g2.fillRect(left + inset, top + inset + NOTCH, width - inset * 2,
                height - (inset + NOTCH) * 2);
        g2.setColor(LIGHT);
        g2.fillRect(left + inset + NOTCH, top + inset, width - (inset + NOTCH) * 2, BEVEL);
        g2.fillRect(left + inset, top + inset + NOTCH, BEVEL, height - (inset + NOTCH) * 2);
        g2.setColor(fill);
        g2.fillRect(left + INSET, top + INSET, width - INSET * 2, height - INSET * 2);
    }
}
