package view;

import interface_adapter.game.GameState;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Draws the player's health in the top-left corner: a wooden panel with the wizard's face and a
 * wooden bar that fills red with health. Layout and art follow
 * {@code docs/ui/health-bars/README.md}; every piece is already scaled, so it is drawn 1:1.
 *
 * <p>So the bar reads as an amount and not just a fraction, thin dividers split it into one
 * segment per point of health (each hit removes one segment), and the exact health is written
 * over it as "current / max".
 */
public class PlayerHealthHud {
    /** Where the whole HUD sits on screen. */
    static final int HUD_LEFT = 12;
    static final int HUD_TOP = 12;
    /** The red fill's full width; its width always snaps to this many pixels' multiples. */
    static final int FILL_FULL_WIDTH = 224;
    static final int FILL_STEP = 4;
    /** Segments narrower than this are too crowded to divide, so no dividers are drawn. */
    static final int MIN_SEGMENT_WIDTH = 8;
    static final int DIVIDER_WIDTH = 2;
    // Positions of each piece inside the HUD, from the spec.
    private static final int FRAME_LEFT = 80;
    private static final int FRAME_TOP = 24;
    private static final int TROUGH_LEFT = 96;
    private static final int TROUGH_TOP = 32;
    private static final int FILL_LEFT = 100;
    private static final int FILL_TOP = 36;
    private static final int FILL_HEIGHT = 20;
    private static final int FACE_LEFT = 9;
    private static final int FACE_TOP = 9;
    private static final Color DIVIDER_COLOR = new Color(31, 26, 26, 150);
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color TEXT_OUTLINE_COLOR = new Color(31, 26, 26);
    private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);

    private final BufferedImage frame = HudImage.load("wood-bar-frame.png");
    private final BufferedImage trough = HudImage.load("wood-bar-trough.png");
    private final BufferedImage fill = HudImage.load("player-health-fill.png");
    private final BufferedImage panel = HudImage.load("wood-panel.png");
    private final BufferedImage face = HudImage.load("wizard-face.png");

    /**
     * Returns how wide the red fill is for the given health.
     *
     * @param health    current health, 0 or more
     * @param maxHealth starting health, at least 1
     * @return {@code 224 x health / maxHealth} rounded to a multiple of 4; at least 4 while
     *     health is above 0, and 0 at 0 health
     */
    static int fillWidth(int health, int maxHealth) {
        if (health <= 0) {
            return 0;
        }
        double exactWidth = (double) FILL_FULL_WIDTH * health / maxHealth;
        int steps = (int) Math.round(exactWidth / FILL_STEP);
        int width = Math.max(1, steps) * FILL_STEP;
        return Math.min(FILL_FULL_WIDTH, width);
    }

    /**
     * Returns whether the bar is divided into one segment per point of health.
     *
     * @param maxHealth starting health, at least 1
     * @return {@code true} if there are at least two segments and each is at least
     *     {@link #MIN_SEGMENT_WIDTH} pixels wide
     */
    static boolean showsDividers(int maxHealth) {
        return maxHealth > 1 && FILL_FULL_WIDTH / maxHealth >= MIN_SEGMENT_WIDTH;
    }

    /**
     * Returns the text written over the bar.
     *
     * @param health    current health
     * @param maxHealth starting health
     * @return for example {@code "7 / 10"}
     */
    static String healthText(int health, int maxHealth) {
        return health + " / " + maxHealth;
    }

    /**
     * Draws the HUD for the given snapshot.
     *
     * @param graphics where to draw
     * @param state    the snapshot giving the player's health
     */
    public void draw(Graphics2D graphics, GameState state) {
        int health = state.getPlayerHealth();
        int maxHealth = state.getPlayerMaxHealth();
        int barLeft = HUD_LEFT + FILL_LEFT;
        int barTop = HUD_TOP + FILL_TOP;

        graphics.drawImage(frame, HUD_LEFT + FRAME_LEFT, HUD_TOP + FRAME_TOP, null);
        graphics.drawImage(trough, HUD_LEFT + TROUGH_LEFT, HUD_TOP + TROUGH_TOP, null);
        int fillWidth = fillWidth(health, maxHealth);
        if (fillWidth > 0) {
            // Only the left part of the fill image, as wide as the health allows.
            graphics.drawImage(fill, barLeft, barTop, barLeft + fillWidth,
                    barTop + FILL_HEIGHT, 0, 0, fillWidth, FILL_HEIGHT, null);
        }
        if (showsDividers(maxHealth)) {
            drawDividers(graphics, maxHealth, barLeft, barTop);
        }
        drawHealthText(graphics, healthText(health, maxHealth), barLeft, barTop);
        graphics.drawImage(panel, HUD_LEFT, HUD_TOP, null);
        graphics.drawImage(face, HUD_LEFT + FACE_LEFT, HUD_TOP + FACE_TOP, null);
    }

    /**
     * Draws a divider at the end of every segment but the last. Each divider sits exactly where
     * the fill ends at that health, so a hit always takes the fill back to a divider.
     */
    private static void drawDividers(Graphics2D graphics, int maxHealth, int barLeft,
                                     int barTop) {
        graphics.setColor(DIVIDER_COLOR);
        for (int segment = 1; segment < maxHealth; segment++) {
            int boundary = barLeft + fillWidth(segment, maxHealth);
            graphics.fillRect(boundary - DIVIDER_WIDTH / 2, barTop, DIVIDER_WIDTH, FILL_HEIGHT);
        }
    }

    /** Writes the text centred on the bar, outlined so it reads on red and on the dark trough. */
    private static void drawHealthText(Graphics2D graphics, String text, int barLeft,
                                       int barTop) {
        graphics.setFont(TEXT_FONT);
        FontMetrics metrics = graphics.getFontMetrics();
        int textX = barLeft + (FILL_FULL_WIDTH - metrics.stringWidth(text)) / 2;
        int textY = barTop + (FILL_HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent();

        graphics.setColor(TEXT_OUTLINE_COLOR);
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetY = -1; offsetY <= 1; offsetY++) {
                if (offsetX != 0 || offsetY != 0) {
                    graphics.drawString(text, textX + offsetX, textY + offsetY);
                }
            }
        }
        graphics.setColor(TEXT_COLOR);
        graphics.drawString(text, textX, textY);
    }
}
