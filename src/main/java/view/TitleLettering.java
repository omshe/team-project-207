package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * The words on the title screen: the game's name in gold blackletter with a dark outline, a
 * drop shadow and a shine that sweeps across it now and then; the tagline between two
 * ornaments underneath; and the controls hint in the bottom-left corner. Other screens can
 * letter their own title the same way in another {@link Palette}, such as the death screen's
 * blood red.
 */
final class TitleLettering {
    /** The tagline under the title. */
    static final String TAGLINE = "Draw your spells";
    /** The controls hint in the bottom-left corner. */
    static final String CONTROLS = "Up/Down choose  -  Enter select";
    /** The title's main gold, between its light top and its deep bottom. */
    static final Color GOLD = new Color(242, 190, 70);
    /** The title screen's colours: gold letters with a purple shadow. */
    static final Palette GILDED = new Palette(GOLD, new Color(255, 238, 166),
            new Color(212, 120, 40), new Color(70, 32, 112), new Color(255, 255, 236, 200));

    private static final Color INK = new Color(24, 12, 36);
    private static final Color TAGLINE_COLOR = new Color(206, 192, 246);
    private static final Color ORNAMENT = new Color(196, 150, 72);
    private static final Color SMALL_PRINT = new Color(214, 204, 236);

    private static final float TITLE_SIZE = GameFonts.TITLE_GRID * 5;
    private static final int TITLE_PIXEL = 5;
    private static final int TITLE_BASELINE = 168;
    private static final int SHADOW_DROP = 10;
    private static final double LIGHT_SHARE = 0.36;
    private static final double DEEP_SHARE = 0.22;
    private static final int SHINE_PERIOD = 420;
    private static final int SHINE_TICKS = 70;
    private static final int SHINE_WIDTH = 26;
    private static final int SHINE_SLANT = 40;

    private static final float TAGLINE_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int TAGLINE_BASELINE = 218;
    private static final int TAGLINE_OUTLINE = 2;
    private static final int ORNAMENT_GAP = 16;
    private static final int ORNAMENT_LINE = 56;
    private static final int ORNAMENT_THICKNESS = 2;
    private static final int DIAMOND = 5;

    private static final float SMALL_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int MARGIN = 16;

    private final Font titleFont = GameFonts.title(TITLE_SIZE);
    private final Font smallFont = GameFonts.text(SMALL_SIZE);
    private final Font taglineFont = GameFonts.text(TAGLINE_SIZE);
    private final Palette palette;

    /** Creates the title screen's gold lettering. */
    TitleLettering() {
        this(GILDED);
    }

    /**
     * Creates lettering whose title is in other colours. The tagline and the controls hint keep
     * the title screen's colours.
     *
     * @param palette the colours to letter the title in
     */
    TitleLettering(Palette palette) {
        this.palette = palette;
    }

    /**
     * Draws the title and the tagline.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param title    the game's name
     * @param width    the scene's width
     * @param tick     animation tick
     */
    void drawTitle(Graphics2D graphics, String title, int width, int tick) {
        drawName(graphics, title, width, tick);
        drawTagline(graphics, width);
    }

    /**
     * Draws only the title, without the tagline.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param title    the words to letter
     * @param width    the scene's width
     * @param tick     animation tick, which times the shine
     */
    void drawName(Graphics2D graphics, String title, int width, int tick) {
        int x = (width - PixelText.width(graphics, titleFont, title)) / 2;
        Shape letters = PixelText.shape(graphics, titleFont, title, x, TITLE_BASELINE);
        Shape shadow = AffineTransform.getTranslateInstance(0, SHADOW_DROP)
                .createTransformedShape(letters);
        PixelText.fillOutline(graphics, shadow, palette.shadow, TITLE_PIXEL);
        graphics.setColor(palette.shadow);
        graphics.fill(shadow);
        PixelText.fillOutline(graphics, letters, INK, TITLE_PIXEL);
        fillBanded(graphics, letters);
        drawShine(graphics, letters, tick);
    }

    /**
     * Draws the controls hint in the bottom-left corner.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param height   the scene's height
     */
    void drawFooter(Graphics2D graphics, int height) {
        PixelText.draw(graphics, smallFont, CONTROLS, MARGIN, height - MARGIN, SMALL_PRINT, INK,
                TAGLINE_OUTLINE);
    }

    /** Fills the letters, lighter across the top and deeper along the bottom. */
    private void fillBanded(Graphics2D graphics, Shape letters) {
        Rectangle box = letters.getBounds();
        int lightBottom = box.y + snap(box.height * LIGHT_SHARE);
        int deepTop = box.y + box.height - snap(box.height * DEEP_SHARE);
        Graphics2D bands = (Graphics2D) graphics.create();
        try {
            bands.clip(letters);
            bands.setColor(palette.main);
            bands.fill(box);
            bands.setColor(palette.light);
            bands.fillRect(box.x, box.y, box.width, lightBottom - box.y);
            bands.setColor(palette.deep);
            bands.fillRect(box.x, deepTop, box.width, box.y + box.height - deepTop);
        } finally {
            bands.dispose();
        }
    }

    /** Sweeps a slanted band of light across the letters once every few seconds. */
    private void drawShine(Graphics2D graphics, Shape letters, int tick) {
        int phase = tick % SHINE_PERIOD;
        if (phase >= SHINE_TICKS) {
            return;
        }
        Rectangle box = letters.getBounds();
        double travel = box.width + SHINE_SLANT + SHINE_WIDTH;
        int left = snap(box.x - SHINE_SLANT - SHINE_WIDTH + travel * phase / SHINE_TICKS);
        Path2D band = new Path2D.Double();
        band.moveTo(left + SHINE_SLANT, box.y);
        band.lineTo(left + SHINE_SLANT + SHINE_WIDTH, box.y);
        band.lineTo(left + SHINE_WIDTH, box.y + box.height);
        band.lineTo(left, box.y + box.height);
        band.closePath();
        Graphics2D shine = (Graphics2D) graphics.create();
        try {
            shine.clip(letters);
            shine.setColor(palette.shine);
            shine.fill(band);
        } finally {
            shine.dispose();
        }
    }

    /** Draws the tagline between its two ornaments, under the title. */
    private void drawTagline(Graphics2D graphics, int width) {
        int textWidth = PixelText.width(graphics, taglineFont, TAGLINE);
        int center = width / 2;
        PixelText.drawCentered(graphics, taglineFont, TAGLINE, center, TAGLINE_BASELINE,
                TAGLINE_COLOR, INK, TAGLINE_OUTLINE);
        int middle = TAGLINE_BASELINE - (int) (TAGLINE_SIZE / 2) + 1;
        int leftEnd = center - textWidth / 2 - ORNAMENT_GAP;
        int rightEnd = center + textWidth / 2 + ORNAMENT_GAP;
        drawOrnament(graphics, leftEnd - ORNAMENT_LINE, leftEnd, middle);
        drawOrnament(graphics, rightEnd, rightEnd + ORNAMENT_LINE, middle);
    }

    /** A thin line between two small diamonds, the pixel-art flourish beside the tagline. */
    private static void drawOrnament(Graphics2D graphics, int left, int right, int middle) {
        graphics.setColor(INK);
        graphics.fillRect(left - 1, middle - ORNAMENT_THICKNESS / 2 - 1, right - left + 2,
                ORNAMENT_THICKNESS + 2);
        graphics.setColor(ORNAMENT);
        graphics.fillRect(left, middle - ORNAMENT_THICKNESS / 2, right - left,
                ORNAMENT_THICKNESS);
        drawDiamond(graphics, left, middle);
        drawDiamond(graphics, right, middle);
    }

    private static void drawDiamond(Graphics2D graphics, int x, int y) {
        for (int row = -DIAMOND; row <= DIAMOND; row++) {
            int half = DIAMOND - Math.abs(row);
            graphics.setColor(INK);
            graphics.fillRect(x - half - 1, y + row, half * 2 + 3, 1);
        }
        for (int row = -DIAMOND + 1; row <= DIAMOND - 1; row++) {
            int half = DIAMOND - 1 - Math.abs(row);
            graphics.setColor(ORNAMENT);
            graphics.fillRect(x - half, y + row, half * 2 + 1, 1);
        }
    }

    private static int snap(double value) {
        return (int) Math.round(value / TITLE_PIXEL) * TITLE_PIXEL;
    }

    /** The colours one screen letters its title in. */
    static final class Palette {
        private final Color main;
        private final Color light;
        private final Color deep;
        private final Color shadow;
        private final Color shine;

        /**
         * Creates a palette.
         *
         * @param main   the letters' main colour
         * @param light  the band across the top of the letters
         * @param deep   the band along the bottom of the letters
         * @param shadow the drop shadow under the letters
         * @param shine  the light that sweeps across the letters now and then
         */
        Palette(Color main, Color light, Color deep, Color shadow, Color shine) {
            this.main = main;
            this.light = light;
            this.deep = deep;
            this.shadow = shadow;
            this.shine = shine;
        }
    }
}
