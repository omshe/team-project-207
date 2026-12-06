package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The title screen's light: flickering warm pools around the wall torches with their flames
 * dancing, a slow violet glow behind the title, a soft shadow behind the menu choices so they
 * read clearly, and a dark vignette that pulls the eye to the middle. The glow is drawn in
 * four-pixel blocks so it steps like the pixel art around it.
 */
final class TitleLighting {
    /** Screen pixels per block of light. */
    static final int BLOCK = 4;

    private static final int WIDTH = TitleBackdrop.WIDTH;
    private static final int HEIGHT = TitleBackdrop.HEIGHT;

    private static final Color TORCH_CORE = new Color(255, 176, 84, 120);
    private static final Color TORCH_EDGE = new Color(255, 120, 40, 0);
    private static final float TORCH_RADIUS = 168f;
    private static final float TORCH_RADIUS_SWING = 10f;
    private static final double FLICKER_FAST = 0.37;
    private static final double FLICKER_SLOW = 0.11;
    private static final double FLICKER_FAST_SHARE = 0.10;
    private static final double FLICKER_SLOW_SHARE = 0.08;
    private static final double TORCH_PHASE = 1.7;
    private static final double BASE_BRIGHTNESS = 0.82;

    private static final Color MAGIC_CORE = new Color(150, 110, 255, 70);
    private static final Color MAGIC_EDGE = new Color(150, 110, 255, 0);
    private static final int MAGIC_X = WIDTH / 2;
    private static final int MAGIC_Y = 150;
    private static final float MAGIC_RADIUS = 330f;
    private static final double MAGIC_PULSE = 0.03;
    private static final double MAGIC_PULSE_SHARE = 0.25;

    private static final Color FLAME_OUTER = new Color(255, 112, 32);
    private static final Color FLAME_MIDDLE = new Color(255, 182, 72);
    private static final Color FLAME_CORE = new Color(255, 244, 186);
    private static final int FLAME_PIXEL = 2;
    private static final int FLAME_WIDTH = 4;
    private static final int FLAME_BASE_HEIGHT = 7;
    /** Extra flame height, in flame pixels, for each step of the flicker; loops. */
    private static final int[] FLAME_GROWTH = {0, 2, 1, 3, 1, 2, 0, 1};
    private static final int FLAME_TICKS = 5;
    private static final int FLAME_STAGGER = 3;

    private static final float[] VIGNETTE_STOPS = {0f, 0.5f, 1f};
    private static final Color[] VIGNETTE_COLORS = {
        new Color(6, 3, 12, 0), new Color(6, 3, 12, 30), new Color(6, 3, 12, 225),
    };
    private static final float VIGNETTE_RADIUS = 640f;
    private static final int VIGNETTE_CENTER_Y = 300;
    private static final int TOP_SHADE_HEIGHT = 120;
    private static final Color TOP_SHADE = new Color(6, 3, 12, 200);
    private static final Color TOP_CLEAR = new Color(6, 3, 12, 0);

    private static final Color SHADE_CORE = new Color(8, 4, 16, 120);
    private static final Color SHADE_EDGE = new Color(8, 4, 16, 0);
    private static final int SHADE_X = WIDTH / 2;
    private static final int SHADE_Y = 360;
    private static final float SHADE_RADIUS = 250f;
    private static final double SHADE_SQUASH = 0.55;

    private final List<Point> flames;
    private final BufferedImage glow;
    private final BufferedImage vignette;

    /**
     * Creates the light for a hall.
     *
     * @param flames where each torch flame is, in hall pixels
     */
    TitleLighting(List<Point> flames) {
        this.flames = List.copyOf(flames);
        glow = new BufferedImage(WIDTH / BLOCK, HEIGHT / BLOCK, BufferedImage.TYPE_INT_ARGB);
        vignette = buildVignette();
    }

    /**
     * Returns how bright a torch is at a moment, so neighbouring torches flicker out of step.
     *
     * @param torch which torch, counted from 0
     * @param tick  animation tick
     * @return a brightness between about 0.64 and 1
     */
    static double flicker(int torch, int tick) {
        double fast = Math.sin(tick * FLICKER_FAST + torch * TORCH_PHASE);
        double slow = Math.sin(tick * FLICKER_SLOW + torch * TORCH_PHASE * 2);
        return BASE_BRIGHTNESS + FLICKER_FAST_SHARE * fast + FLICKER_SLOW_SHARE * slow;
    }

    /**
     * Draws the torch pools and the glow behind the title.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void drawGlow(Graphics2D graphics, int tick) {
        Graphics2D blocks = glow.createGraphics();
        try {
            blocks.setComposite(AlphaComposite.Clear);
            blocks.fillRect(0, 0, glow.getWidth(), glow.getHeight());
            blocks.setComposite(AlphaComposite.SrcOver);
            double pulse = 1 - MAGIC_PULSE_SHARE + MAGIC_PULSE_SHARE * Math.sin(tick * MAGIC_PULSE);
            paintPool(blocks, MAGIC_X, MAGIC_Y, MAGIC_RADIUS, MAGIC_CORE, MAGIC_EDGE, pulse);
            for (int index = 0; index < flames.size(); index++) {
                Point flame = flames.get(index);
                double brightness = flicker(index, tick);
                float radius = (float) (TORCH_RADIUS + TORCH_RADIUS_SWING * (brightness - 1));
                paintPool(blocks, flame.x, flame.y, radius, TORCH_CORE, TORCH_EDGE, brightness);
            }
        } finally {
            blocks.dispose();
        }
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(glow, 0, 0, WIDTH, HEIGHT, null);
    }

    /**
     * Draws each torch's flame as a small tongue of fire that grows and shrinks.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void drawFlames(Graphics2D graphics, int tick) {
        for (int index = 0; index < flames.size(); index++) {
            Point flame = flames.get(index);
            int step = tick / FLAME_TICKS + index * FLAME_STAGGER;
            int height = FLAME_BASE_HEIGHT + FLAME_GROWTH[step % FLAME_GROWTH.length];
            int left = flame.x - FLAME_WIDTH * FLAME_PIXEL / 2;
            int bottom = flame.y + FLAME_BASE_HEIGHT * FLAME_PIXEL / 2;
            fillColumn(graphics, FLAME_OUTER, left, bottom, FLAME_WIDTH, height);
            fillColumn(graphics, FLAME_MIDDLE, left + FLAME_PIXEL, bottom, FLAME_WIDTH - 2,
                    height - 2);
            fillColumn(graphics, FLAME_CORE, left + FLAME_PIXEL, bottom, 1, height - 4);
        }
    }

    /**
     * Darkens a wide oval behind the menu choices, so the words stand out from the floor.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     */
    void drawMenuShade(Graphics2D graphics) {
        Graphics2D shade = (Graphics2D) graphics.create();
        try {
            shade.translate(SHADE_X, SHADE_Y);
            shade.scale(1, SHADE_SQUASH);
            shade.setPaint(new RadialGradientPaint(0f, 0f, SHADE_RADIUS, new float[] {0f, 1f},
                    new Color[] {SHADE_CORE, SHADE_EDGE}));
            int reach = (int) Math.ceil(SHADE_RADIUS);
            shade.fillRect(-reach, -reach, reach * 2, reach * 2);
        } finally {
            shade.dispose();
        }
    }

    /**
     * Darkens the edges and the top of the screen.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     */
    void drawVignette(Graphics2D graphics) {
        graphics.drawImage(vignette, 0, 0, null);
    }

    /**
     * Paints one round pool of light into a block-sized buffer.
     *
     * @param blocks     graphics of an image one pixel per {@link #BLOCK} screen pixels
     * @param x          the pool's centre, in screen pixels
     * @param y          the pool's centre, in screen pixels
     * @param radius     how far the light reaches, in screen pixels
     * @param core       the colour at the centre
     * @param edge       the colour at the rim, usually fully see-through
     * @param brightness how strongly to paint it, from 0 (not at all) to 1; clamped
     */
    static void paintPool(Graphics2D blocks, int x, int y, float radius, Color core,
                          Color edge, double brightness) {
        Composite previous = blocks.getComposite();
        float alpha = (float) Math.max(0, Math.min(1, brightness));
        blocks.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        float blockRadius = radius / BLOCK;
        blocks.setPaint(new RadialGradientPaint(x / (float) BLOCK, y / (float) BLOCK,
                blockRadius, new float[] {0f, 1f}, new Color[] {core, edge}));
        int reach = (int) Math.ceil(blockRadius);
        blocks.fillRect(x / BLOCK - reach, y / BLOCK - reach, reach * 2, reach * 2);
        blocks.setComposite(previous);
    }

    /**
     * Fills a column of flame pixels standing on a baseline. Does nothing for an empty column.
     *
     * @param graphics       where to draw
     * @param color          the column's colour
     * @param left           the column's left edge, in screen pixels
     * @param bottom         the baseline the column stands on, in screen pixels
     * @param widthInPixels  how many flame pixels wide it is
     * @param heightInPixels how many flame pixels tall it is
     */
    static void fillColumn(Graphics2D graphics, Color color, int left, int bottom,
                           int widthInPixels, int heightInPixels) {
        if (widthInPixels <= 0 || heightInPixels <= 0) {
            return;
        }
        graphics.setColor(color);
        graphics.fillRect(left, bottom - heightInPixels * FLAME_PIXEL,
                widthInPixels * FLAME_PIXEL, heightInPixels * FLAME_PIXEL);
    }

    private static BufferedImage buildVignette() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setPaint(new RadialGradientPaint(WIDTH / 2f, VIGNETTE_CENTER_Y,
                    VIGNETTE_RADIUS, VIGNETTE_STOPS, VIGNETTE_COLORS));
            graphics.fillRect(0, 0, WIDTH, HEIGHT);
            graphics.setPaint(new LinearGradientPaint(0, 0, 0, TOP_SHADE_HEIGHT,
                    new float[] {0f, 1f}, new Color[] {TOP_SHADE, TOP_CLEAR}));
            graphics.fillRect(0, 0, WIDTH, TOP_SHADE_HEIGHT);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
