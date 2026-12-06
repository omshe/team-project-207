package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * The death screen's results, carved on a stone tablet: enemies defeated, time survived and
 * waves cleared, each beside its pixel icon, then the score under a divider. The tablet rises
 * into place and its rows land one at a time, each value flashing white before it settles to
 * gold, the score last. Once a run card is saved, the tablet shows the card instead, framed the
 * same way.
 */
final class ResultsTablet {
    /** Labels of the rows, top to bottom; the last is the score. */
    static final String[] LABELS = {"Enemies defeated", "Time survived", "Waves cleared",
        "Score"};
    /** The tablet's width while it shows the results. */
    static final int WIDTH = 440;
    /** The tablet's height, the same for the results and a card. */
    static final int HEIGHT = 180;
    /** The colour a value settles to. */
    static final Color VALUE = new Color(255, 210, 92);

    private static final Color FILL = new Color(30, 14, 30, 240);
    private static final Color LABEL = new Color(226, 212, 236);
    private static final Color FLASH = new Color(255, 252, 240);
    private static final Color OUTLINE = new Color(22, 12, 34);
    private static final Color DIVIDER = new Color(120, 70, 96);
    private static final Color DIVIDER_SHADOW = new Color(14, 6, 18);
    private static final int TEXT_OUTLINE = 2;

    private static final Font LABEL_FONT = GameFonts.text(GameFonts.TEXT_GRID * 2);
    private static final Font VALUE_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 3);
    private static final Font SCORE_LABEL_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 3);
    private static final Font SCORE_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 4);
    private static final PixelIcon[] ICONS = {
        ResultIcons.SKULL, ResultIcons.HOURGLASS, ResultIcons.BANNER, ResultIcons.CROWN,
    };

    private static final int PADDING = 22;
    private static final int ROWS_TOP = 16;
    private static final int ROW_HEIGHT = 34;
    private static final int ICON_SCALE = 3;
    private static final int ICON_GAP = 14;
    private static final int LABEL_DROP = 22;
    private static final int VALUE_DROP = 25;
    private static final int DIVIDER_GAP = 6;
    private static final int DIVIDER_THICKNESS = 2;
    private static final int DIAMOND = 4;
    private static final int SCORE_GAP = 6;
    private static final int SCORE_DROP = 32;
    private static final int SCORE_ICON_SCALE = 4;
    private static final int CARD_MARGIN = 6;

    /** Ticks the tablet takes to rise into place. */
    private static final int RISE_TICKS = 12;
    private static final int RISE_DROP = 12;
    /** Ticks between one row landing and the next. */
    private static final int ROW_TICKS = 10;
    /** The score waits a little longer than the other rows. */
    private static final int SCORE_PAUSE = 8;
    private static final int FLASH_TICKS = 7;

    /**
     * Returns how long the tablet takes to rise and show every row.
     *
     * @return ticks from its first appearance until the score has landed
     */
    static int revealTicks() {
        return landingTick(LABELS.length - 1) + FLASH_TICKS;
    }

    /**
     * Draws the tablet, centred on a column.
     *
     * @param graphics where to draw
     * @param centerX  x the tablet is centred on
     * @param top      the tablet's top edge once it has risen into place
     * @param values   the shown value of each row in {@link #LABELS}' order
     * @param preview  a saved run card to show instead of the results, or {@code null}
     * @param tick     ticks since the tablet began to appear; nothing shows before 0
     */
    void draw(Graphics2D graphics, int centerX, int top, String[] values, BufferedImage preview,
              int tick) {
        if (tick < 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            double risen = Math.min(1, tick / (double) RISE_TICKS);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) risen));
            int y = top + (int) Math.round(RISE_DROP * (1 - risen)) / 2 * 2;
            if (preview != null) {
                drawCard(g2, centerX, y, preview);
            } else {
                int left = centerX - WIDTH / 2;
                StoneFrame.draw(g2, left, y, WIDTH, HEIGHT, FILL);
                drawRows(g2, left, y, values, tick);
            }
        } finally {
            g2.dispose();
        }
    }

    private static void drawRows(Graphics2D g2, int left, int top, String[] values, int tick) {
        int right = left + WIDTH - PADDING;
        int inside = left + PADDING;
        int rowTop = top + ROWS_TOP;
        for (int row = 0; row < LABELS.length - 1; row++) {
            int since = tick - landingTick(row);
            if (since >= 0) {
                PixelIcon icon = ICONS[row];
                icon.draw(g2, inside, rowTop + (ROW_HEIGHT - icon.height() * ICON_SCALE) / 2,
                        ICON_SCALE);
                int labelLeft = inside + icon.width() * ICON_SCALE + ICON_GAP;
                PixelText.draw(g2, LABEL_FONT, LABELS[row], labelLeft, rowTop + LABEL_DROP,
                        LABEL, OUTLINE, TEXT_OUTLINE);
                drawValue(g2, VALUE_FONT, values[row], right, rowTop + VALUE_DROP, since);
            }
            rowTop += ROW_HEIGHT;
        }
        int dividerY = rowTop + DIVIDER_GAP;
        int scoreRow = LABELS.length - 1;
        int since = tick - landingTick(scoreRow);
        if (since < 0) {
            return;
        }
        drawDivider(g2, inside, right, dividerY);
        int scoreTop = dividerY + SCORE_GAP;
        PixelIcon crown = ICONS[scoreRow];
        crown.draw(g2, inside, scoreTop + (SCORE_DROP - crown.height() * SCORE_ICON_SCALE) / 2
                + DIVIDER_GAP, SCORE_ICON_SCALE);
        int labelLeft = inside + crown.width() * SCORE_ICON_SCALE + ICON_GAP;
        PixelText.draw(g2, SCORE_LABEL_FONT, LABELS[scoreRow], labelLeft,
                scoreTop + SCORE_DROP, LABEL, OUTLINE, TEXT_OUTLINE);
        drawValue(g2, SCORE_FONT, values[scoreRow], right, scoreTop + SCORE_DROP + 2, since);
    }

    /** Draws a value right-aligned, white while it lands and gold once it has settled. */
    private static void drawValue(Graphics2D g2, Font font, String value, int right,
                                  int baseline, int since) {
        Color color = VALUE;
        if (since < FLASH_TICKS) {
            color = FLASH;
        }
        int width = PixelText.width(g2, font, value);
        PixelText.draw(g2, font, value, right - width, baseline, color, OUTLINE,
                TEXT_OUTLINE + 1);
    }

    /** A carved line across the tablet with a small diamond in its middle. */
    private static void drawDivider(Graphics2D g2, int left, int right, int y) {
        g2.setColor(DIVIDER_SHADOW);
        g2.fillRect(left, y + DIVIDER_THICKNESS, right - left, DIVIDER_THICKNESS);
        g2.setColor(DIVIDER);
        g2.fillRect(left, y, right - left, DIVIDER_THICKNESS);
        int middle = (left + right) / 2;
        for (int row = -DIAMOND; row <= DIAMOND; row++) {
            int half = DIAMOND - Math.abs(row);
            g2.setColor(DIVIDER);
            g2.fillRect(middle - half, y + row + DIVIDER_THICKNESS / 2, half * 2 + 1, 1);
        }
    }

    /** Frames a saved run card at the tablet's height, as wide as the card needs. */
    private static void drawCard(Graphics2D g2, int centerX, int top, BufferedImage card) {
        int inner = HEIGHT - (StoneFrame.INSET + CARD_MARGIN) * 2;
        int cardWidth = (int) Math.round(inner * card.getWidth() / (double) card.getHeight());
        int width = cardWidth + (StoneFrame.INSET + CARD_MARGIN) * 2;
        int left = centerX - width / 2;
        StoneFrame.draw(g2, left, top, width, HEIGHT, FILL);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(card, left + StoneFrame.INSET + CARD_MARGIN,
                top + StoneFrame.INSET + CARD_MARGIN, cardWidth, inner, null);
    }

    /** The tick a row lands on, counted from when the tablet began to appear. */
    private static int landingTick(int row) {
        int landing = RISE_TICKS + row * ROW_TICKS;
        if (row == LABELS.length - 1) {
            landing += SCORE_PAUSE;
        }
        return landing;
    }
}
