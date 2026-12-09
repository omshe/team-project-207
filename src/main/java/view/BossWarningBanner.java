package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;

/**
 * Announces a boss wave arcade style, across the upper middle of the screen: a dark band edged
 * with yellow-and-black hazard stripes (scrolling in opposite directions) opens, "WARNING"
 * flashes between two pixel-art warning signs with the boss's line under it, the screen's edges
 * pulse red, and after about three seconds the band closes again. Everything keeps to a 2 px
 * pixel grid, and the text is drawn without smoothing in the game's pixel font.
 */
final class BossWarningBanner {
    /** How long the whole warning lasts, in simulation ticks (60 a second). */
    static final int DURATION_TICKS = 180;
    private static final int OPEN_TICKS = 10;
    private static final int CLOSE_TICKS = 12;
    // "WARNING" flashes on and off at first, then stays lit until the band closes.
    private static final int BLINK_ON_TICKS = 10;
    private static final int BLINK_OFF_TICKS = 5;
    private static final int BLINK_UNTIL_TICK = 100;
    private static final int PIXEL = 2;
    /** The band's centre sits this share of the way down the screen, above the wizard. */
    private static final double CENTRE_SHARE = 0.3;
    static final int STRIPE_HEIGHT = 16;
    private static final int INNER_HEIGHT = 92;
    private static final int STRIPE_PERIOD = 12;
    private static final int EDGE_LINE = PIXEL;
    private static final int TITLE_RISE = 0;
    private static final int LINE_DROP = 28;
    private static final int SIGN_SCALE = 3;
    private static final int SIGN_GAP = 18;
    private static final int SHADOW_DROP = 4;
    // The red pulse along the screen's edges: stepped bands, fading inward.
    private static final int EDGE_BANDS = 4;
    private static final int EDGE_BAND_WIDTH = 6;
    private static final int EDGE_MAX_ALPHA = 90;
    private static final int PULSE_TICKS = 36;

    static final Color HAZARD_YELLOW = new Color(255, 204, 0);
    static final Color HAZARD_BLACK = new Color(26, 20, 14);
    private static final Color BAND = new Color(22, 14, 8, 220);
    static final Color TITLE = new Color(255, 214, 32);
    private static final Color TITLE_SHADOW = new Color(196, 64, 8);
    private static final Color LINE_COLOR = new Color(255, 238, 196);
    private static final Color OUTLINE = new Color(26, 14, 6);
    private static final Color EDGE_RED = new Color(220, 24, 16);
    private static final String[] SIGN_ROWS = {
        ".......K.......",
        "......KYK......",
        "......KYK......",
        ".....KYYYK.....",
        ".....KYKYK.....",
        "....KYYKYYK....",
        "....KYYKYYK....",
        "...KYYYKYYYK...",
        "...KYYYYYYYK...",
        "..KYYYYKYYYYK..",
        "..KOYYYYYYYOK..",
        ".KOOOOOOOOOOOK.",
        "KKKKKKKKKKKKKKK",
    };

    private final Font titleFont = GameFonts.bold(GameFonts.TEXT_GRID * 5);
    private final Font lineFont = GameFonts.bold(GameFonts.TEXT_GRID * 2);
    private final PixelIcon sign = new PixelIcon(SIGN_ROWS, Map.of(
            'K', HAZARD_BLACK, 'Y', HAZARD_YELLOW, 'O', new Color(232, 144, 0)));

    /**
     * Returns whether the warning is still showing.
     *
     * @param ticks simulation ticks since the boss's wave started
     * @return {@code true} for the first {@value #DURATION_TICKS} ticks
     */
    static boolean isShowing(long ticks) {
        return ticks >= 0 && ticks < DURATION_TICKS;
    }

    /**
     * Returns the y of the band's centre line.
     *
     * @param screenHeight the screen's height, in pixels
     * @return the centre, in screen pixels, on the 2 px grid
     */
    static int centreY(int screenHeight) {
        return (int) Math.round(screenHeight * CENTRE_SHARE / PIXEL) * PIXEL;
    }

    /**
     * Returns how far open the band is: it opens from its centre line, holds, then closes.
     *
     * @param ticks simulation ticks since the boss's wave started
     * @return 0 when shut, 1 when fully open
     */
    static double openness(long ticks) {
        if (!isShowing(ticks)) {
            return 0;
        }
        if (ticks < OPEN_TICKS) {
            return (double) (ticks + 1) / OPEN_TICKS;
        }
        long untilEnd = DURATION_TICKS - ticks;
        if (untilEnd < CLOSE_TICKS) {
            return (double) untilEnd / CLOSE_TICKS;
        }
        return 1;
    }

    /**
     * Draws the warning as it looks the given number of ticks after the boss's wave started.
     * Nothing is drawn once it is over.
     *
     * @param graphics     where to draw, in screen coordinates; its state is left unchanged
     * @param line         the line under "WARNING", such as "The Werebear approaches"
     * @param ticks        simulation ticks since the boss's wave started
     * @param screenWidth  the screen's width, in pixels
     * @param screenHeight the screen's height, in pixels
     */
    void draw(Graphics2D graphics, String line, long ticks, int screenWidth, int screenHeight) {
        double open = openness(ticks);
        if (open <= 0) {
            return;
        }
        Graphics2D banner = (Graphics2D) graphics.create();
        try {
            banner.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            drawEdgePulse(banner, ticks, open, screenWidth, screenHeight);
            int centre = centreY(screenHeight);
            int fullHalf = INNER_HEIGHT / 2 + STRIPE_HEIGHT;
            int half = Math.max(PIXEL, (int) Math.round(fullHalf * open / PIXEL) * PIXEL);
            banner.clipRect(0, centre - half, screenWidth, half * 2);
            drawBand(banner, ticks, centre, screenWidth);
            if (titleLit(ticks)) {
                drawTitle(banner, centre, screenWidth);
            }
            PixelText.drawCentered(banner, lineFont, line.toUpperCase(), screenWidth / 2,
                    centre + LINE_DROP, LINE_COLOR, OUTLINE, PIXEL);
        } finally {
            banner.dispose();
        }
    }

    /** "WARNING" blinks while the warning is young, then stays lit. */
    private static boolean titleLit(long ticks) {
        if (ticks >= BLINK_UNTIL_TICK) {
            return true;
        }
        return ticks % (BLINK_ON_TICKS + BLINK_OFF_TICKS) < BLINK_ON_TICKS;
    }

    /** The dark band and its two strips of hazard stripes, scrolling opposite ways. */
    private static void drawBand(Graphics2D graphics, long ticks, int centre, int width) {
        int innerTop = centre - INNER_HEIGHT / 2;
        graphics.setColor(BAND);
        graphics.fillRect(0, innerTop, width, INNER_HEIGHT);
        int offset = (int) (ticks % STRIPE_PERIOD);
        drawStripes(graphics, innerTop - STRIPE_HEIGHT, width, offset);
        drawStripes(graphics, innerTop + INNER_HEIGHT, width, STRIPE_PERIOD - offset);
    }

    /**
     * Draws one strip of diagonal yellow-and-black stripes, built at half size and doubled so
     * the diagonals step in whole 2 px pixels, with a dark line along each edge.
     *
     * @param graphics where to draw
     * @param top the strip's top edge, in pixels
     * @param width the strip's width, in pixels
     * @param offset how many half-size pixels the stripes are shifted along; changing it each tick
     *     makes them move
     */
    static void drawStripes(Graphics2D graphics, int top, int width, int offset) {
        int cellsWide = (width + PIXEL - 1) / PIXEL;
        int cellsHigh = STRIPE_HEIGHT / PIXEL;
        BufferedImage strip = new BufferedImage(cellsWide, cellsHigh,
                BufferedImage.TYPE_INT_ARGB);
        int yellow = HAZARD_YELLOW.getRGB();
        int black = HAZARD_BLACK.getRGB();
        for (int y = 0; y < cellsHigh; y++) {
            for (int x = 0; x < cellsWide; x++) {
                int position = Math.floorMod(x + y + offset, STRIPE_PERIOD);
                if (position < STRIPE_PERIOD / 2) {
                    strip.setRGB(x, y, yellow);
                } else {
                    strip.setRGB(x, y, black);
                }
            }
        }
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(strip, 0, top, cellsWide * PIXEL, STRIPE_HEIGHT, null);
        graphics.setColor(HAZARD_BLACK);
        graphics.fillRect(0, top, width, EDGE_LINE);
        graphics.fillRect(0, top + STRIPE_HEIGHT - EDGE_LINE, width, EDGE_LINE);
    }

    /** "WARNING" with a deep orange drop shadow, between two warning signs. */
    private void drawTitle(Graphics2D graphics, int centre, int width) {
        int baseline = centre + TITLE_RISE;
        int middle = width / 2;
        PixelText.drawCentered(graphics, titleFont, "WARNING", middle, baseline + SHADOW_DROP,
                TITLE_SHADOW, OUTLINE, PIXEL);
        PixelText.drawCentered(graphics, titleFont, "WARNING", middle, baseline, TITLE,
                OUTLINE, PIXEL);
        int titleHalf = PixelText.width(graphics, titleFont, "WARNING") / 2;
        int signWidth = sign.width() * SIGN_SCALE;
        int signHeight = sign.height() * SIGN_SCALE;
        int signTop = baseline - signHeight + SHADOW_DROP;
        sign.draw(graphics, middle - titleHalf - SIGN_GAP - signWidth, signTop, SIGN_SCALE);
        sign.draw(graphics, middle + titleHalf + SIGN_GAP, signTop, SIGN_SCALE);
    }

    /** Pulses red along the screen's edges, in stepped bands that fade toward the middle. */
    private static void drawEdgePulse(Graphics2D graphics, long ticks, double open, int width,
                                      int height) {
        double phase = (double) (ticks % PULSE_TICKS) / PULSE_TICKS;
        double strength = (1 - Math.cos(phase * 2 * Math.PI)) / 2 * open;
        Graphics2D edges = (Graphics2D) graphics.create();
        try {
            for (int band = 0; band < EDGE_BANDS; band++) {
                float alpha = (float) (strength * EDGE_MAX_ALPHA * (EDGE_BANDS - band)
                        / EDGE_BANDS / 255.0);
                edges.setComposite(AlphaComposite.SrcOver.derive(alpha));
                edges.setColor(EDGE_RED);
                int inset = band * EDGE_BAND_WIDTH;
                edges.fillRect(inset, inset, width - 2 * inset, EDGE_BAND_WIDTH);
                edges.fillRect(inset, height - inset - EDGE_BAND_WIDTH, width - 2 * inset,
                        EDGE_BAND_WIDTH);
                edges.fillRect(inset, inset + EDGE_BAND_WIDTH, EDGE_BAND_WIDTH,
                        height - 2 * (inset + EDGE_BAND_WIDTH));
                edges.fillRect(width - inset - EDGE_BAND_WIDTH, inset + EDGE_BAND_WIDTH,
                        EDGE_BAND_WIDTH, height - 2 * (inset + EDGE_BAND_WIDTH));
            }
        } finally {
            edges.dispose();
        }
    }
}
