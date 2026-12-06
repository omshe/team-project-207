package view;

import interface_adapter.enemy_wave.BossBarDisplayData;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws a living boss's health centred along the bottom of the screen, the way arcade boss
 * fights do: the boss's portrait in a gold-rimmed medallion, a long iron bar framed in gold
 * running out of it, the boss's name above the bar in the title screen's blackletter, and its
 * exact health ("14 / 20") above the bar's far end. Everything keeps to a 2 px pixel grid.
 *
 * <p>The red fill is anchored at the portrait and drains away from it. Three notches mark the
 * bar's quarters. When the boss first appears, the bar charges up from empty. Each hit shakes
 * the bar for a moment and leaves a pale stretch of lost health that holds and then drains down
 * to the fill, so the size of a hit reads at a glance.
 *
 * <p>While the boss is enraged, the fill turns to embers, the gold trim pulses red-hot, its
 * portrait is tinted red (matching how the boss itself is drawn) and "Enraged" is written after
 * its name.
 *
 * <p>It keeps the animation's state (the charge-up, the pale stretch, the shake) between
 * frames, so it must be drawn once per painted frame, on one thread.
 */
public class BossHealthBar {
    /**
     * The bar's frame, from outer edge to outer edge. It leaves a 480 px fill, so the quarter
     * notches land exactly on the 2 px grid, 120 px apart.
     */
    static final int BAR_WIDTH = 492;
    static final int BAR_HEIGHT = 26;
    /** Gap between the bar's bottom edge and the screen's bottom edge. */
    static final int BOTTOM_MARGIN = 32;
    /** The portrait medallion is square; it overlaps the bar's left end. */
    static final int MEDALLION_SIZE = 64;
    private static final int MEDALLION_OVERLAP = 10;
    // The frame's layers, from the outside in: a dark outline, the gold trim and a dark gap.
    private static final int PIXEL = 2;
    private static final int FRAME_DEPTH = 3 * PIXEL;
    /** How far the fill sits inside the frame's outer edge, on every side. */
    static final int FILL_INSET = FRAME_DEPTH;
    static final int FILL_HEIGHT = BAR_HEIGHT - 2 * FILL_INSET;
    /** The fill's width at full health. */
    static final int FILL_FULL_WIDTH = BAR_WIDTH - 2 * FILL_INSET;
    /** The bar is split into this many equal parts by notches. */
    static final int NOTCH_PARTS = 4;
    /** How many frames the bar takes to charge up when a boss appears. */
    static final int INTRO_FRAMES = 45;
    /** How many frames the pale lost-health stretch holds after a hit before it drains. */
    static final int TRAIL_HOLD_FRAMES = 30;
    /** How fast the pale stretch drains once it starts, in pixels per frame. */
    static final double TRAIL_DRAIN_PER_FRAME = 3;
    /** How many frames the bar shakes after a hit, and how far it moves. */
    static final int SHAKE_FRAMES = 8;
    private static final int SHAKE_DISTANCE = PIXEL;
    /** How many frames one red-hot pulse of the enraged trim takes. */
    private static final int PULSE_FRAMES = 40;
    /** How far toward white the pale stretch is, from the fill's colours. */
    private static final double PALE_SHARE = 0.6;
    // Each portrait file is drawn at 6 screen pixels per art pixel; the medallion shows it at 4.
    private static final int PORTRAIT_FILE_SCALE = 6;
    private static final int PORTRAIT_SCALE = 4;
    private static final int TEXT_GAP = 6;
    private static final int NAME_INDENT = 14;
    private static final int TAG_GAP = 10;
    // The gem on the bar's far end: rows of a dark diamond with a gold one inside it.
    private static final int[] GEM_OUTLINE_ROWS = {1, 3, 5, 7, 9, 7, 5, 3, 1};
    private static final int[] GEM_ROWS = {1, 3, 5, 7, 5, 3, 1};

    private static final Color OUTLINE = new Color(20, 10, 18);
    private static final Color TROUGH = new Color(42, 16, 26);
    private static final Color GOLD = new Color(214, 164, 64);
    private static final Color GOLD_LIGHT = new Color(255, 222, 128);
    private static final Color GOLD_DARK = new Color(140, 92, 36);
    private static final Color RED_HOT = new Color(240, 72, 40);
    private static final Color MEDALLION_BACK = new Color(40, 26, 44);
    private static final Color NOTCH = new Color(20, 10, 18, 170);
    private static final Color NAME_COLOR = new Color(255, 236, 200);
    private static final Color HEALTH_COLOR = new Color(255, 236, 200);
    private static final Color ENRAGED_COLOR = new Color(255, 112, 64);
    private static final Color TEXT_OUTLINE = new Color(20, 10, 18);
    /** The calm fill's rows, top to bottom: highlight, light, body (most rows) and shadow. */
    private static final Color[] CALM_FILL = {new Color(255, 126, 116), new Color(232, 62, 72),
        new Color(184, 30, 52), new Color(120, 16, 40)};
    /** The enraged fill's rows: the same light and dark bands, burning orange. */
    private static final Color[] ENRAGED_FILL = {new Color(255, 226, 128),
        new Color(255, 156, 52), new Color(222, 84, 24), new Color(146, 40, 18)};

    private final Font nameFont = GameFonts.title(GameFonts.TITLE_GRID * 2);
    private final Font textFont = GameFonts.bold(GameFonts.TEXT_GRID * 2);
    private final Map<String, BufferedImage> portraits = new HashMap<>();
    private final Map<String, BufferedImage> enragedPortraits = new HashMap<>();
    // Animation state, kept between frames: which boss (and health) was last drawn, how far its
    // charge-up has got, the pale lost-health stretch and its hold, and the shake after a hit.
    private String shownBoss = "";
    private int shownMaxHealth;
    private int shownHealth;
    private int introFrame;
    private long frame;
    private double trailWidth;
    private int trailHoldLeft;
    private int shakeLeft;

    /** Creates the bar with no portraits; every boss is shown with an empty medallion. */
    public BossHealthBar() {
        this(Map.of());
    }

    /**
     * Creates the bar.
     *
     * @param portraitFiles the file name in {@code /ui/hud/} of each boss's 78 x 78 portrait
     *                      (drawn at 6 px per art pixel), by type ID; a boss without one is
     *                      shown with an empty medallion
     * @throws IllegalStateException if a portrait is missing or unreadable
     */
    public BossHealthBar(Map<String, String> portraitFiles) {
        for (Map.Entry<String, String> portrait : portraitFiles.entrySet()) {
            BufferedImage image = shrink(HudImage.load(portrait.getValue()));
            portraits.put(portrait.getKey(), image);
            enragedPortraits.put(portrait.getKey(), EnemySprite.tintRed(image));
        }
    }

    /**
     * Returns the medallion's left edge, so the medallion and bar together are centred.
     *
     * @param screenWidth the screen's width, in pixels
     * @return the left edge, in screen pixels
     */
    static int medallionLeft(int screenWidth) {
        int totalWidth = MEDALLION_SIZE - MEDALLION_OVERLAP + BAR_WIDTH;
        return (screenWidth - totalWidth) / 2;
    }

    /**
     * Returns the bar frame's left edge: the frame runs out of the medallion's right side.
     *
     * @param screenWidth the screen's width, in pixels
     * @return the left edge, in screen pixels
     */
    static int barLeft(int screenWidth) {
        return medallionLeft(screenWidth) + MEDALLION_SIZE - MEDALLION_OVERLAP;
    }

    /**
     * Returns the bar frame's top edge, {@value #BOTTOM_MARGIN} px above the screen's bottom.
     *
     * @param screenHeight the screen's height, in pixels
     * @return the top edge, in screen pixels
     */
    static int barTop(int screenHeight) {
        return screenHeight - BOTTOM_MARGIN - BAR_HEIGHT;
    }

    /**
     * Returns the top edge of the whole boss HUD, including the name above the bar, so other
     * HUD pieces can keep clear of it.
     *
     * @param screenHeight the screen's height, in pixels
     * @return the top edge, in screen pixels
     */
    static int hudTop(int screenHeight) {
        int barCentre = barTop(screenHeight) + BAR_HEIGHT / 2;
        return barCentre - MEDALLION_SIZE / 2;
    }

    /**
     * Returns how wide the fill is for the given health.
     *
     * @param health    current health, 0 or more
     * @param maxHealth starting health, at least 1
     * @return {@link #FILL_FULL_WIDTH} times the share of health left, rounded to the 2 px
     *     grid; at least 2 while health is above 0, and 0 at 0 health
     */
    static int fillWidth(int health, int maxHealth) {
        if (health <= 0) {
            return 0;
        }
        double exactWidth = (double) FILL_FULL_WIDTH * health / maxHealth;
        int steps = (int) Math.round(exactWidth / PIXEL);
        return Math.min(FILL_FULL_WIDTH, Math.max(1, steps) * PIXEL);
    }

    /**
     * Returns where the notch after the given number of parts sits, counting from the
     * portrait end.
     *
     * @param fillLeft the fill's left edge
     * @param part     how many parts lie before the notch, from 1 to {@code NOTCH_PARTS - 1}
     * @return the notch's x
     */
    static int notchX(int fillLeft, int part) {
        return fillLeft + FILL_FULL_WIDTH * part / NOTCH_PARTS;
    }

    /**
     * Draws the boss's health for one frame and moves its animation on by one frame.
     *
     * @param graphics     where to draw, in screen coordinates; its rendering hints are
     *                     restored afterwards
     * @param bar          the boss's display values
     * @param screenWidth  the screen's width, in pixels
     * @param screenHeight the screen's height, in pixels
     */
    public void draw(Graphics2D graphics, BossBarDisplayData bar, int screenWidth,
                     int screenHeight) {
        int fillWidth = fillWidth(bar.getHealth(), bar.getMaxHealth());
        int shownWidth = advance(bar, fillWidth);
        int trail = snapToGrid(trailWidth);

        Graphics2D hud = (Graphics2D) graphics.create();
        try {
            hud.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            hud.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            hud.translate(shakeOffset(), 0);
            int left = barLeft(screenWidth);
            int top = barTop(screenHeight);
            drawFrame(hud, left, top, trimColor(bar));
            int fillLeft = left + FILL_INSET;
            int fillTop = top + FILL_INSET;
            if (introDone() && trail > shownWidth) {
                drawFill(hud, paleRows(bar), fillLeft + shownWidth, fillTop,
                        trail - shownWidth);
            }
            drawFill(hud, fillRows(bar), fillLeft, fillTop, shownWidth);
            drawNotches(hud, fillLeft, fillTop);
            drawGem(hud, left + BAR_WIDTH, top + BAR_HEIGHT / 2);
            drawLabels(hud, bar, left, top);
            drawMedallion(hud, bar, medallionLeft(screenWidth),
                    top + BAR_HEIGHT / 2 - MEDALLION_SIZE / 2);
        } finally {
            hud.dispose();
        }
    }

    /**
     * Moves the animation on by one frame and returns how wide to draw the fill. A new boss, or
     * the same kind of boss with new maximum health, restarts the charge-up. A hit restarts the
     * shake and the pale stretch's hold; once the hold runs out, the stretch drains toward the
     * fill. Healing resets the stretch to the fill.
     *
     * @param bar       the boss's display values this frame
     * @param fillWidth the fill's width for its health
     * @return the fill's width to draw: {@code fillWidth}, or less while charging up
     */
    int advance(BossBarDisplayData bar, int fillWidth) {
        boolean sameBoss = bar.getTypeId().equals(shownBoss)
                && bar.getMaxHealth() == shownMaxHealth;
        if (!sameBoss) {
            introFrame = 0;
            frame = 0;
            shakeLeft = 0;
            trailWidth = fillWidth;
            trailHoldLeft = 0;
        } else if (trailWidth < fillWidth) {
            trailWidth = fillWidth;
            trailHoldLeft = 0;
        } else if (bar.getHealth() < shownHealth) {
            trailHoldLeft = TRAIL_HOLD_FRAMES;
            shakeLeft = SHAKE_FRAMES;
        } else if (trailHoldLeft > 0) {
            trailHoldLeft--;
        } else {
            trailWidth = Math.max(fillWidth, trailWidth - TRAIL_DRAIN_PER_FRAME);
        }
        shownBoss = bar.getTypeId();
        shownMaxHealth = bar.getMaxHealth();
        shownHealth = bar.getHealth();
        frame++;
        if (shakeLeft > 0) {
            shakeLeft--;
        }
        if (introFrame < INTRO_FRAMES) {
            introFrame++;
            return snapToGrid((double) fillWidth * introFrame / INTRO_FRAMES);
        }
        return fillWidth;
    }

    /**
     * Returns the pale lost-health stretch's current width.
     *
     * @return the stretch's width, measured from the portrait end like the fill; never less
     *     than the fill's width once the charge-up is over
     */
    double trailWidth() {
        return trailWidth;
    }

    private boolean introDone() {
        return introFrame >= INTRO_FRAMES;
    }

    /**
     * Returns how far the bar is pushed sideways this frame: it alternates left and right
     * while the bar shakes after a hit.
     *
     * @return {@code -2} or {@code 2} while shaking, otherwise 0
     */
    int shakeOffset() {
        if (shakeLeft == 0) {
            return 0;
        }
        if (shakeLeft % 2 == 0) {
            return SHAKE_DISTANCE;
        }
        return -SHAKE_DISTANCE;
    }

    /** Rounds a width up to the 2 px grid, so the pale stretch keeps to it too. */
    private static int snapToGrid(double width) {
        return (int) Math.ceil(width / PIXEL - 1e-9) * PIXEL;
    }

    /** The gold trim while calm; once enraged, it pulses between gold and red-hot. */
    private Color trimColor(BossBarDisplayData bar) {
        if (!bar.isEnraged()) {
            return GOLD;
        }
        double phase = (double) (frame % PULSE_FRAMES) / PULSE_FRAMES;
        double heat = (1 - Math.cos(phase * 2 * Math.PI)) / 2;
        return mix(GOLD, RED_HOT, heat);
    }

    private static Color[] fillRows(BossBarDisplayData bar) {
        if (bar.isEnraged()) {
            return ENRAGED_FILL;
        }
        return CALM_FILL;
    }

    private static Color[] paleRows(BossBarDisplayData bar) {
        Color[] rows = fillRows(bar);
        Color[] pale = new Color[rows.length];
        for (int row = 0; row < rows.length; row++) {
            pale[row] = toPale(rows[row]);
        }
        return pale;
    }

    /**
     * Draws the frame: a dark outline with notched corners, the gold trim (lit along its top,
     * shaded along its bottom) and the dark trough the fill lies in.
     */
    private static void drawFrame(Graphics2D graphics, int left, int top, Color trim) {
        graphics.setColor(OUTLINE);
        notchedRect(graphics, left, top, BAR_WIDTH, BAR_HEIGHT);
        graphics.setColor(trim);
        notchedRect(graphics, left + PIXEL, top + PIXEL, BAR_WIDTH - 2 * PIXEL,
                BAR_HEIGHT - 2 * PIXEL);
        graphics.setColor(mix(trim, GOLD_LIGHT, 0.6));
        graphics.fillRect(left + 2 * PIXEL, top + PIXEL, BAR_WIDTH - 4 * PIXEL, PIXEL);
        graphics.setColor(mix(trim, GOLD_DARK, 0.7));
        graphics.fillRect(left + 2 * PIXEL, top + BAR_HEIGHT - 2 * PIXEL,
                BAR_WIDTH - 4 * PIXEL, PIXEL);
        graphics.setColor(TROUGH);
        graphics.fillRect(left + 2 * PIXEL, top + 2 * PIXEL, BAR_WIDTH - 4 * PIXEL,
                BAR_HEIGHT - 4 * PIXEL);
    }

    /** Fills a box whose four corners are cut off by one pixel step. */
    private static void notchedRect(Graphics2D graphics, int left, int top, int width,
                                    int height) {
        graphics.fillRect(left + PIXEL, top, width - 2 * PIXEL, height);
        graphics.fillRect(left, top + PIXEL, width, height - 2 * PIXEL);
    }

    /** Draws a stretch of fill in horizontal bands: highlight, light, body and shadow. */
    private static void drawFill(Graphics2D graphics, Color[] rows, int left, int top,
                                 int width) {
        if (width <= 0) {
            return;
        }
        int bodyHeight = FILL_HEIGHT - 3 * PIXEL;
        graphics.setColor(rows[2]);
        graphics.fillRect(left, top, width, FILL_HEIGHT);
        graphics.setColor(rows[0]);
        graphics.fillRect(left, top, width, PIXEL);
        graphics.setColor(rows[1]);
        graphics.fillRect(left, top + PIXEL, width, PIXEL);
        graphics.setColor(rows[3]);
        graphics.fillRect(left, top + 2 * PIXEL + bodyHeight, width, PIXEL);
    }

    private static void drawNotches(Graphics2D graphics, int fillLeft, int fillTop) {
        graphics.setColor(NOTCH);
        for (int part = 1; part < NOTCH_PARTS; part++) {
            graphics.fillRect(notchX(fillLeft, part) - PIXEL / 2, fillTop, PIXEL, FILL_HEIGHT);
        }
    }

    /** Draws the gem capping the bar's far end, centred on the given point. */
    private static void drawGem(Graphics2D graphics, int centreX, int centreY) {
        drawDiamond(graphics, GEM_OUTLINE_ROWS, OUTLINE, centreX, centreY);
        drawDiamond(graphics, GEM_ROWS, GOLD, centreX, centreY);
        graphics.setColor(GOLD_LIGHT);
        graphics.fillRect(centreX - PIXEL, centreY - PIXEL, PIXEL, PIXEL);
    }

    /** Draws a diamond row by row; each entry is a row's width in pixel steps. */
    private static void drawDiamond(Graphics2D graphics, int[] rows, Color color, int centreX,
                                    int centreY) {
        graphics.setColor(color);
        int top = centreY - rows.length * PIXEL / 2;
        for (int row = 0; row < rows.length; row++) {
            int width = rows[row] * PIXEL;
            graphics.fillRect(centreX - width / 2, top + row * PIXEL, width, PIXEL);
        }
    }

    /** Writes the boss's name (and "Enraged") above the bar, and its health at the far end. */
    private void drawLabels(Graphics2D graphics, BossBarDisplayData bar, int left, int top) {
        int baseline = top - TEXT_GAP;
        int nameLeft = left + NAME_INDENT;
        PixelText.draw(graphics, nameFont, bar.getName(), nameLeft, baseline, NAME_COLOR,
                TEXT_OUTLINE, PIXEL);
        if (bar.isEnraged()) {
            int tagLeft = nameLeft + PixelText.width(graphics, nameFont, bar.getName())
                    + TAG_GAP;
            PixelText.draw(graphics, textFont, "Enraged", tagLeft, baseline, ENRAGED_COLOR,
                    TEXT_OUTLINE, PIXEL);
        }
        String health = PlayerHealthHud.healthText(bar.getHealth(), bar.getMaxHealth());
        int healthLeft = left + BAR_WIDTH - FILL_INSET
                - PixelText.width(graphics, textFont, health);
        PixelText.draw(graphics, textFont, health, healthLeft, baseline, HEALTH_COLOR,
                TEXT_OUTLINE, PIXEL);
    }

    /** Draws the medallion: the same frame as the bar's, around the boss's portrait. */
    private void drawMedallion(Graphics2D graphics, BossBarDisplayData bar, int left,
                               int top) {
        Color trim = trimColor(bar);
        graphics.setColor(OUTLINE);
        notchedRect(graphics, left, top, MEDALLION_SIZE, MEDALLION_SIZE);
        graphics.setColor(trim);
        notchedRect(graphics, left + PIXEL, top + PIXEL, MEDALLION_SIZE - 2 * PIXEL,
                MEDALLION_SIZE - 2 * PIXEL);
        graphics.setColor(mix(trim, GOLD_LIGHT, 0.6));
        graphics.fillRect(left + 2 * PIXEL, top + PIXEL, MEDALLION_SIZE - 4 * PIXEL, PIXEL);
        graphics.fillRect(left + PIXEL, top + 2 * PIXEL, PIXEL, MEDALLION_SIZE - 4 * PIXEL);
        graphics.setColor(mix(trim, GOLD_DARK, 0.7));
        graphics.fillRect(left + 2 * PIXEL, top + MEDALLION_SIZE - 2 * PIXEL,
                MEDALLION_SIZE - 4 * PIXEL, PIXEL);
        graphics.fillRect(left + MEDALLION_SIZE - 2 * PIXEL, top + 2 * PIXEL, PIXEL,
                MEDALLION_SIZE - 4 * PIXEL);
        graphics.setColor(OUTLINE);
        graphics.fillRect(left + 2 * PIXEL, top + 2 * PIXEL, MEDALLION_SIZE - 4 * PIXEL,
                MEDALLION_SIZE - 4 * PIXEL);
        graphics.setColor(MEDALLION_BACK);
        int inner = FRAME_DEPTH;
        graphics.fillRect(left + inner, top + inner, MEDALLION_SIZE - 2 * inner,
                MEDALLION_SIZE - 2 * inner);
        BufferedImage portrait = portraitFor(bar);
        if (portrait != null) {
            int size = portrait.getWidth() * PORTRAIT_SCALE;
            int offset = (MEDALLION_SIZE - size) / 2;
            graphics.drawImage(portrait, left + offset, top + offset, size, size, null);
        }
    }

    /** The boss's portrait, tinted red once enraged, or {@code null} if it has none. */
    private BufferedImage portraitFor(BossBarDisplayData bar) {
        if (bar.isEnraged()) {
            return enragedPortraits.get(bar.getTypeId());
        }
        return portraits.get(bar.getTypeId());
    }

    /** Takes one pixel from every block of a portrait file, giving the art at 1 px per pixel. */
    private static BufferedImage shrink(BufferedImage file) {
        int width = file.getWidth() / PORTRAIT_FILE_SCALE;
        int height = file.getHeight() / PORTRAIT_FILE_SCALE;
        BufferedImage art = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                art.setRGB(x, y, file.getRGB(x * PORTRAIT_FILE_SCALE,
                        y * PORTRAIT_FILE_SCALE));
            }
        }
        return art;
    }

    /**
     * Returns a colour moved most of the way to white, for the pale lost-health stretch.
     *
     * @param color the fill colour
     * @return the colour {@value #PALE_SHARE} of the way to white, with the same alpha
     */
    static Color toPale(Color color) {
        return new Color(towardWhite(color.getRed()), towardWhite(color.getGreen()),
                towardWhite(color.getBlue()), color.getAlpha());
    }

    private static int towardWhite(int channel) {
        return (int) Math.round(channel + (255 - channel) * PALE_SHARE);
    }

    /** Mixes two colours: 0 gives the first, 1 the second. */
    private static Color mix(Color from, Color to, double share) {
        return new Color(blend(from.getRed(), to.getRed(), share),
                blend(from.getGreen(), to.getGreen(), share),
                blend(from.getBlue(), to.getBlue(), share));
    }

    private static int blend(int from, int to, double share) {
        return (int) Math.round(from + (to - from) * share);
    }
}
