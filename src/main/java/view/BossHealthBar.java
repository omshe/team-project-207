package view;

import interface_adapter.enemy_wave.BossBarDisplayData;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws a living boss's health in the top-right corner, as a mirror image of the player's HUD
 * in the top-left ({@link PlayerHealthHud}): a wooden panel holding the boss's portrait, with
 * the same wooden bar running out of its left side. The red fill is anchored at the portrait and
 * drains away from it, the exact health is written on the bar ("18 / 20"), and the boss's name
 * sits under the bar. The fill's width is rounded to 4 px like the player's, to keep to the art's
 * pixel grid.
 *
 * <p>Unlike the player's bar, it is not split into one segment per point of health: a boss has
 * too much health for even segments (20 into 224 px gives 11.2 px each, which the 4 px grid turns
 * into a mix of 8 and 12 px boxes), and more every time it returns. Instead, three notches mark
 * its quarters, which land exactly on the grid (56 px apart) whatever its health. Each hit shows
 * as a pale stretch of lost health that holds for a moment and then drains down to the fill, so
 * the size of a hit still reads at a glance.
 *
 * <p>While the boss is enraged, the fill turns orange and its portrait is tinted red, matching
 * how the boss itself is drawn. All the wood art is drawn 1:1, like the player's.
 */
public class BossHealthBar {
    /** Gap between the HUD and the screen's top and right edges, as for the player's HUD. */
    static final int HUD_MARGIN = 12;
    static final int PANEL_SIZE = 96;
    static final int FRAME_WIDTH = 256;
    static final int FRAME_HEIGHT = 44;
    static final int TROUGH_WIDTH = 232;
    // Positions mirrored from the player's HUD: the bar overlaps the panel by 16 px, the trough
    // sits 8 px inside the frame's far end and the fill 4 px inside the trough.
    private static final int PANEL_OVERLAP = 16;
    private static final int TROUGH_INSET = 8;
    private static final int FILL_INSET = 4;
    static final int FRAME_TOP = 24;
    private static final int TROUGH_TOP = 32;
    static final int FILL_TOP = 36;
    private static final int FILL_HEIGHT = 20;
    private static final int FACE_INSET = 9;
    private static final int NAME_GAP = 18;
    private static final Color DIVIDER_COLOR = new Color(31, 26, 26, 150);
    /** The bar is split into this many equal parts by notches. */
    static final int NOTCH_PARTS = 4;
    /** How many frames the pale lost-health stretch holds after a hit before it drains. */
    static final int TRAIL_HOLD_FRAMES = 30;
    /** How fast the pale stretch drains once it starts, in pixels per frame. */
    static final double TRAIL_DRAIN_PER_FRAME = 3;
    /** How far toward white the pale stretch is, from the fill's colours. */
    private static final double PALE_SHARE = 0.6;
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color TEXT_OUTLINE_COLOR = new Color(31, 26, 26);
    private static final Font HEALTH_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    /** The enraged fill keeps the red fill's light and dark rows, shifted to orange. */
    private static final double ORANGE_GREEN_SHARE = 0.55;

    private final int screenWidth;
    private final BufferedImage frame = HudImage.load("wood-bar-frame.png");
    private final BufferedImage trough = HudImage.load("wood-bar-trough.png");
    private final BufferedImage fill = HudImage.load("player-health-fill.png");
    private final BufferedImage enragedFill = toOrange(fill);
    private final BufferedImage trailFill = toPale(fill);
    private final BufferedImage enragedTrailFill = toPale(enragedFill);
    private final BufferedImage panel = HudImage.load("wood-panel.png");
    private final Map<String, BufferedImage> portraits = new HashMap<>();
    private final Map<String, BufferedImage> enragedPortraits = new HashMap<>();
    // The pale lost-health stretch: how wide it is (it never drops below the fill), how many
    // frames it still holds, and which boss and health it was last drawn for.
    private double trailWidth;
    private int trailHoldLeft;
    private String trailBoss = "";
    private int trailMaxHealth;
    private int trailHealth;

    /**
     * Creates the bar with no portraits; every boss is shown with an empty panel.
     *
     * @param screenWidth the screen's width, in pixels
     */
    public BossHealthBar(int screenWidth) {
        this(screenWidth, Map.of());
    }

    /**
     * Creates the bar.
     *
     * @param screenWidth   the screen's width, in pixels
     * @param portraitFiles the file name in {@code /ui/hud/} of each boss's 78 x 78 portrait, by
     *                      type ID; a boss without one is shown with an empty panel
     * @throws IllegalStateException if a portrait is missing or unreadable
     */
    public BossHealthBar(int screenWidth, Map<String, String> portraitFiles) {
        this.screenWidth = screenWidth;
        for (Map.Entry<String, String> portrait : portraitFiles.entrySet()) {
            BufferedImage image = HudImage.load(portrait.getValue());
            portraits.put(portrait.getKey(), image);
            enragedPortraits.put(portrait.getKey(), EnemySprite.tintRed(image));
        }
    }

    /**
     * Returns the panel's left edge, so the HUD ends {@value #HUD_MARGIN} px from the right edge.
     *
     * @return the left edge, in screen pixels
     */
    int panelLeft() {
        return screenWidth - HUD_MARGIN - PANEL_SIZE;
    }

    /**
     * Returns the bar frame's left edge: the frame runs out of the panel's left side.
     *
     * @return the left edge, in screen pixels
     */
    int frameLeft() {
        return panelLeft() + PANEL_OVERLAP - FRAME_WIDTH;
    }

    /**
     * Returns the right edge of the red fill when full, where the fill is anchored.
     *
     * @return the right edge, in screen pixels
     */
    int fillRight() {
        return frameLeft() + TROUGH_INSET + TROUGH_WIDTH - FILL_INSET;
    }

    /**
     * Draws the boss's health.
     *
     * @param graphics where to draw, in screen coordinates
     * @param bar      the boss's display values
     */
    public void draw(Graphics2D graphics, BossBarDisplayData bar) {
        int frameLeft = frameLeft();
        drawMirrored(graphics, frame, frameLeft, HUD_MARGIN + FRAME_TOP);
        drawMirrored(graphics, trough, frameLeft + TROUGH_INSET, HUD_MARGIN + TROUGH_TOP);

        int fillWidth = PlayerHealthHud.fillWidth(bar.getHealth(), bar.getMaxHealth());
        int fillRight = fillRight();
        int fillTop = HUD_MARGIN + FILL_TOP;
        drawFillPart(graphics, trailFor(bar), snapToGrid(updateTrail(bar, fillWidth)),
                fillRight, fillTop);
        drawFillPart(graphics, fillFor(bar), fillWidth, fillRight, fillTop);
        drawNotches(graphics, fillRight, fillTop);

        int barCentre = fillRight - PlayerHealthHud.FILL_FULL_WIDTH / 2;
        graphics.setFont(HEALTH_FONT);
        FontMetrics healthMetrics = graphics.getFontMetrics();
        int healthBaseline = fillTop + (FILL_HEIGHT + healthMetrics.getAscent()
                - healthMetrics.getDescent()) / 2;
        drawOutlinedCentred(graphics, PlayerHealthHud.healthText(bar.getHealth(),
                bar.getMaxHealth()), barCentre, healthBaseline);
        graphics.setFont(NAME_FONT);
        int nameBaseline = HUD_MARGIN + FRAME_TOP + FRAME_HEIGHT + NAME_GAP;
        drawOutlinedCentred(graphics, bar.getName(), barCentre, nameBaseline);

        int panelLeft = panelLeft();
        graphics.drawImage(panel, panelLeft, HUD_MARGIN, null);
        BufferedImage portrait = portraitFor(bar);
        if (portrait != null) {
            graphics.drawImage(portrait, panelLeft + FACE_INSET, HUD_MARGIN + FACE_INSET, null);
        }
    }

    /**
     * Moves the pale lost-health stretch on by one frame and returns its width. A hit leaves it
     * where it was and restarts its hold; once the hold runs out, it drains toward the fill. A
     * new boss, a boss with new maximum health, or healing resets it to the fill.
     *
     * @param bar       the boss's display values this frame
     * @param fillWidth the fill's width this frame
     * @return the stretch's width, measured from the portrait end like the fill; never less
     *     than {@code fillWidth}
     */
    double updateTrail(BossBarDisplayData bar, int fillWidth) {
        boolean sameBoss = bar.getTypeId().equals(trailBoss)
                && bar.getMaxHealth() == trailMaxHealth;
        if (!sameBoss || trailWidth < fillWidth) {
            trailWidth = fillWidth;
            trailHoldLeft = 0;
        } else if (bar.getHealth() < trailHealth) {
            trailHoldLeft = TRAIL_HOLD_FRAMES;
        } else if (trailHoldLeft > 0) {
            trailHoldLeft--;
        } else {
            trailWidth = Math.max(fillWidth, trailWidth - TRAIL_DRAIN_PER_FRAME);
        }
        trailBoss = bar.getTypeId();
        trailMaxHealth = bar.getMaxHealth();
        trailHealth = bar.getHealth();
        return trailWidth;
    }

    /** Rounds a width up to the art's 4 px grid, so the pale stretch keeps to it too. */
    private static int snapToGrid(double width) {
        int step = PlayerHealthHud.FILL_STEP;
        return (int) Math.ceil(width / step - 1e-9) * step;
    }

    /** Draws the given width of a fill image, anchored at the portrait end. */
    private static void drawFillPart(Graphics2D graphics, BufferedImage image, int width,
                                     int fillRight, int fillTop) {
        if (width <= 0) {
            return;
        }
        // Only the right part of the image, so it drains away from the portrait.
        int sourceLeft = image.getWidth() - width;
        graphics.drawImage(image, fillRight - width, fillTop, fillRight, fillTop + FILL_HEIGHT,
                sourceLeft, 0, image.getWidth(), FILL_HEIGHT, null);
    }

    /** The pale version of whichever fill is showing. */
    private BufferedImage trailFor(BossBarDisplayData bar) {
        if (bar.isEnraged()) {
            return enragedTrailFill;
        }
        return trailFill;
    }

    /** The red fill while calm, the orange one once enraged. */
    BufferedImage fillFor(BossBarDisplayData bar) {
        if (bar.isEnraged()) {
            return enragedFill;
        }
        return fill;
    }

    /** The boss's portrait, tinted red once enraged, or {@code null} if it has none. */
    private BufferedImage portraitFor(BossBarDisplayData bar) {
        if (bar.isEnraged()) {
            return enragedPortraits.get(bar.getTypeId());
        }
        return portraits.get(bar.getTypeId());
    }

    /** Draws the notches between the bar's equal parts, in the player's divider style. */
    private static void drawNotches(Graphics2D graphics, int fillRight, int fillTop) {
        graphics.setColor(DIVIDER_COLOR);
        int dividerWidth = PlayerHealthHud.DIVIDER_WIDTH;
        for (int part = 1; part < NOTCH_PARTS; part++) {
            int notch = notchX(fillRight, part);
            graphics.fillRect(notch - dividerWidth / 2, fillTop, dividerWidth, FILL_HEIGHT);
        }
    }

    /** Where the notch after the given number of parts sits, counting from the portrait. */
    static int notchX(int fillRight, int part) {
        return fillRight - PlayerHealthHud.FILL_FULL_WIDTH * part / NOTCH_PARTS;
    }

    /** Draws the image flipped left to right, so the player's bar art points the other way. */
    private static void drawMirrored(Graphics2D graphics, BufferedImage image, int left,
                                     int top) {
        graphics.drawImage(image, left + image.getWidth(), top, left,
                top + image.getHeight(), 0, 0, image.getWidth(), image.getHeight(), null);
    }

    /** White text with a 1 px dark outline, centred on the given x, as on the player's bar. */
    private static void drawOutlinedCentred(Graphics2D graphics, String text, int centreX,
                                            int baseline) {
        int left = centreX - graphics.getFontMetrics().stringWidth(text) / 2;
        graphics.setColor(TEXT_OUTLINE_COLOR);
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetY = -1; offsetY <= 1; offsetY++) {
                if (offsetX != 0 || offsetY != 0) {
                    graphics.drawString(text, left + offsetX, baseline + offsetY);
                }
            }
        }
        graphics.setColor(TEXT_COLOR);
        graphics.drawString(text, left, baseline);
    }

    /**
     * Makes a pale copy of the fill for the lost-health stretch: each pixel moves most of the
     * way to white, keeping its alpha, so the fill's light and dark rows still show faintly.
     */
    static BufferedImage toPale(BufferedImage source) {
        BufferedImage pale = new BufferedImage(source.getWidth(), source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int red = towardWhite((argb >> 16) & 0xFF);
                int green = towardWhite((argb >> 8) & 0xFF);
                int blue = towardWhite(argb & 0xFF);
                pale.setRGB(x, y, (argb & 0xFF000000) | (red << 16) | (green << 8) | blue);
            }
        }
        return pale;
    }

    /** Moves one colour channel {@link #PALE_SHARE} of the way to white. */
    private static int towardWhite(int channel) {
        return (int) Math.round(channel + (255 - channel) * PALE_SHARE);
    }

    /**
     * Makes an orange copy of the red fill: each pixel keeps its red and alpha, and gains green
     * in proportion to its red, so the fill's highlight and shadow rows survive.
     */
    static BufferedImage toOrange(BufferedImage red) {
        BufferedImage orange = new BufferedImage(red.getWidth(), red.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < red.getHeight(); y++) {
            for (int x = 0; x < red.getWidth(); x++) {
                int argb = red.getRGB(x, y);
                int redChannel = (argb >> 16) & 0xFF;
                int green = (int) Math.round(redChannel * ORANGE_GREEN_SHARE);
                int blue = (argb & 0xFF) / 2;
                orange.setRGB(x, y, (argb & 0xFFFF0000) | (green << 8) | blue);
            }
        }
        return orange;
    }
}
