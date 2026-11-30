package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Temporary death screen: darkens the game and writes "You died" in the middle.
 *
 * <p>This is a placeholder until the real death screen is designed. It only draws; the game
 * itself already stops updating the player and the mobs once the player is defeated.
 */
public final class DefeatPlaceholder {
    private static final Color SHADE = new Color(0, 0, 0, 170);
    private static final Color TEXT = new Color(238, 64, 73);
    private static final int FONT_SIZE = 48;
    private static final String MESSAGE = "You died";

    private DefeatPlaceholder() {
    }

    /**
     * Draws the placeholder over the whole panel.
     *
     * @param g2     where to draw
     * @param width  panel width, in pixels
     * @param height panel height, in pixels
     */
    public static void draw(Graphics2D g2, int width, int height) {
        g2.setColor(SHADE);
        g2.fillRect(0, 0, width, height);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        int textX = (width - metrics.stringWidth(MESSAGE)) / 2;
        int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(TEXT);
        g2.drawString(MESSAGE, textX, textY);
    }
}
