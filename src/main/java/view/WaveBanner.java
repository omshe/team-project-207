package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Announces an ordinary wave in the upper middle of the screen: its heading ("Wave 5") in the
 * title screen's blackletter, between two short gold rules that end in small diamonds. It
 * drops in and fades in, holds, then fades out, all within two seconds, so it marks the new
 * wave without hiding the fight for long.
 */
final class WaveBanner {
    /** How long the announcement lasts, in simulation ticks (60 a second). */
    static final int DURATION_TICKS = 120;
    private static final int FADE_IN_TICKS = 12;
    private static final int FADE_OUT_TICKS = 30;
    private static final int DROP = 8;
    private static final int PIXEL = 2;
    /** The heading's baseline sits this share of the way down the screen, above the wizard. */
    private static final double BASELINE_SHARE = 0.3;
    private static final int RULE_GAP = 16;
    private static final int RULE_LENGTH = 56;
    private static final int RULE_RISE = 14;
    private static final int OUTLINE_WIDTH = 3;
    private static final Color TEXT = new Color(255, 236, 200);
    private static final Color OUTLINE = new Color(20, 10, 18);
    private static final Color GOLD = new Color(214, 164, 64);
    private static final Color GOLD_LIGHT = new Color(255, 222, 128);

    private final Font font = GameFonts.title(GameFonts.TITLE_GRID * 2);

    /**
     * Returns how opaque the announcement is.
     *
     * @param ticks simulation ticks since the wave started
     * @return 0 before the wave and once it is over, 1 while it holds, and in between while
     *     it fades in or out
     */
    static double opacity(long ticks) {
        if (ticks < 0 || ticks >= DURATION_TICKS) {
            return 0;
        }
        if (ticks < FADE_IN_TICKS) {
            return (double) (ticks + 1) / FADE_IN_TICKS;
        }
        long untilEnd = DURATION_TICKS - ticks;
        if (untilEnd < FADE_OUT_TICKS) {
            return (double) untilEnd / FADE_OUT_TICKS;
        }
        return 1;
    }

    /**
     * Draws the announcement as it looks the given number of ticks after the wave started.
     * Nothing is drawn for an empty heading or once it is over.
     *
     * @param graphics     where to draw, in screen coordinates; its state is left unchanged
     * @param headline     the wave's heading, such as "Wave 5"
     * @param ticks        simulation ticks since the wave started
     * @param screenWidth  the screen's width, in pixels
     * @param screenHeight the screen's height, in pixels
     */
    void draw(Graphics2D graphics, String headline, long ticks, int screenWidth,
              int screenHeight) {
        double opacity = opacity(ticks);
        if (headline.isEmpty() || opacity <= 0) {
            return;
        }
        Graphics2D banner = (Graphics2D) graphics.create();
        try {
            banner.setComposite(AlphaComposite.SrcOver.derive((float) opacity));
            int drop = 0;
            if (ticks < FADE_IN_TICKS) {
                drop = (int) Math.round(DROP * (1 - opacity) / PIXEL) * PIXEL;
            }
            int baseline = (int) Math.round(screenHeight * BASELINE_SHARE) - drop;
            int centre = screenWidth / 2;
            PixelText.drawCentered(banner, font, headline, centre, baseline, TEXT, OUTLINE,
                    OUTLINE_WIDTH);
            int half = PixelText.width(banner, font, headline) / 2;
            int ruleY = baseline - RULE_RISE;
            drawRule(banner, centre - half - RULE_GAP - RULE_LENGTH, ruleY);
            drawRule(banner, centre + half + RULE_GAP, ruleY);
        } finally {
            banner.dispose();
        }
    }

    /** A short gold rule, outlined, with a small diamond at each end. */
    private static void drawRule(Graphics2D graphics, int left, int y) {
        graphics.setColor(OUTLINE);
        graphics.fillRect(left - PIXEL, y - PIXEL, RULE_LENGTH + 2 * PIXEL, 3 * PIXEL);
        drawDiamond(graphics, left, y, OUTLINE, 2 * PIXEL);
        drawDiamond(graphics, left + RULE_LENGTH, y, OUTLINE, 2 * PIXEL);
        graphics.setColor(GOLD);
        graphics.fillRect(left, y, RULE_LENGTH, PIXEL);
        drawDiamond(graphics, left, y, GOLD_LIGHT, PIXEL);
        drawDiamond(graphics, left + RULE_LENGTH, y, GOLD_LIGHT, PIXEL);
    }

    /** A small stepped diamond centred on the rule's end. */
    private static void drawDiamond(Graphics2D graphics, int centreX, int y, Color color,
                                    int radius) {
        graphics.setColor(color);
        graphics.fillRect(centreX - radius, y, 2 * radius, PIXEL);
        graphics.fillRect(centreX - radius + PIXEL, y - radius + PIXEL,
                2 * (radius - PIXEL), 2 * radius - PIXEL);
    }
}
