package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Draws a short message for the player, such as why a spell was refused, as a small stone
 * plaque centred above the bottom of the screen (clear of the boss bar). It rises into place
 * and fades out, so a message never lingers after it stops mattering.
 */
final class FeedbackToast {
    /** Gap between the plaque's bottom edge and the screen's bottom edge. */
    static final int BOTTOM_GAP = 112;
    private static final int PADDING_X = 12;
    private static final int PADDING_Y = 9;
    private static final int RISE = 6;
    private static final int PIXEL = 2;
    /** The share of a message's life spent rising and fading in, and fading out. */
    private static final double FADE_IN_SHARE = 0.08;
    private static final double FADE_OUT_SHARE = 0.3;
    static final Color TEXT = new Color(255, 236, 200);
    private static final Color FILL = new Color(30, 20, 46, 235);

    private final Font font = GameFonts.text(GameFonts.TEXT_GRID * 2);

    /**
     * Returns how opaque a message is at a point in its life.
     *
     * @param age how far through its life the message is, from 0 (just shown) to 1 (gone)
     * @return 0 outside its life, 1 while it holds, and in between while it fades in or out
     */
    static double opacity(double age) {
        if (age < 0 || age >= 1) {
            return 0;
        }
        if (age < FADE_IN_SHARE) {
            return age / FADE_IN_SHARE;
        }
        if (age > 1 - FADE_OUT_SHARE) {
            return (1 - age) / FADE_OUT_SHARE;
        }
        return 1;
    }

    /**
     * Draws a message at a point in its life. Nothing is drawn for an empty message or one
     * whose life is over.
     *
     * @param graphics     where to draw, in screen coordinates; its state is left unchanged
     * @param message      the message
     * @param age          how far through its life the message is, from 0 (just shown) to 1
     *                     (gone)
     * @param screenWidth  the screen's width, in pixels
     * @param screenHeight the screen's height, in pixels
     */
    void draw(Graphics2D graphics, String message, double age, int screenWidth,
              int screenHeight) {
        double opacity = opacity(age);
        if (message.isEmpty() || opacity <= 0) {
            return;
        }
        Graphics2D toast = (Graphics2D) graphics.create();
        try {
            toast.setComposite(AlphaComposite.SrcOver.derive((float) opacity));
            int textWidth = PixelText.width(toast, font, message);
            int capHeight = toast.getFontMetrics(font).getAscent();
            int width = textWidth + 2 * (PADDING_X + StoneFrame.INSET);
            int height = capHeight + 2 * (PADDING_Y + StoneFrame.INSET);
            int rise = 0;
            if (age < FADE_IN_SHARE) {
                rise = (int) Math.round(RISE * (1 - opacity) / PIXEL) * PIXEL;
            }
            int left = (screenWidth - width) / 2 / PIXEL * PIXEL;
            int top = screenHeight - BOTTOM_GAP - height + rise;
            StoneFrame.draw(toast, left, top, width, height, FILL);
            PixelText.draw(toast, font, message, left + StoneFrame.INSET + PADDING_X,
                    top + StoneFrame.INSET + PADDING_Y + capHeight, TEXT, null, 0);
        } finally {
            toast.dispose();
        }
    }
}
