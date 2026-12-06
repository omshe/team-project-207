package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The death screen's light, in the same hall as the title screen after the fight: the torches
 * have burned down to low red embers trailing smoke, a crimson glow behind the title throbs
 * like a heartbeat that slows and fades away, a cold pale light marks where the wizard fell,
 * and a dark red vignette closes in from the edges. Like the title's light, the glow is drawn
 * in four-pixel blocks.
 */
final class DeathLighting {
    private static final int WIDTH = TitleBackdrop.WIDTH;
    private static final int HEIGHT = TitleBackdrop.HEIGHT;
    private static final int BLOCK = TitleLighting.BLOCK;
    private static final int GRID = TitleBackdrop.SCALE;

    /** Drains the warmth out of the hall the title screen lit. */
    private static final Color WASH = new Color(18, 2, 12, 120);

    private static final Color EMBER_CORE = new Color(255, 72, 40, 96);
    private static final Color EMBER_EDGE = new Color(190, 24, 20, 0);
    private static final float EMBER_RADIUS = 92f;
    private static final double EMBER_FLICKER = 0.23;
    private static final double EMBER_DRIFT = 0.07;
    private static final double EMBER_BASE = 0.7;
    private static final double EMBER_SWING = 0.15;
    private static final double EMBER_PHASE = 2.3;

    private static final Color FLAME_OUTER = new Color(150, 26, 20);
    private static final Color FLAME_MIDDLE = new Color(232, 86, 40);
    private static final Color FLAME_CORE = new Color(255, 186, 120);
    private static final int FLAME_PIXEL = 2;
    private static final int FLAME_WIDTH = 4;
    private static final int FLAME_BASE_HEIGHT = 3;
    /** Extra flame height, in flame pixels, for each step of the guttering; loops. */
    private static final int[] FLAME_GROWTH = {0, 1, 0, 2, 1, 0, 0, 1, 0, 0};
    private static final int FLAME_TICKS = 8;
    private static final int FLAME_STAGGER = 4;
    private static final int FLAME_SINK = 4;

    private static final int SMOKE_PUFFS = 5;
    private static final int SMOKE_RISE = 120;
    private static final double SMOKE_SPEED = 0.45;
    private static final double SMOKE_SWAY = 7;
    private static final double SMOKE_SWAY_RATE = 0.04;
    private static final int SMOKE_SIZE = 4;
    private static final int SMOKE_ALPHA = 150;
    private static final Color SMOKE = new Color(96, 86, 100);

    private static final Color HEART_CORE = new Color(200, 22, 44, 120);
    private static final Color HEART_EDGE = new Color(200, 22, 44, 0);
    private static final int HEART_X = WIDTH / 2;
    private static final int HEART_Y = 140;
    private static final float HEART_RADIUS = 330f;
    /** How bright the glow settles once the heart has stopped. */
    static final double HEART_REST = 0.35;
    /** The tick of the first beat. */
    private static final int FIRST_BEAT = 24;
    private static final int BEAT_INTERVAL = 54;
    private static final int BEAT_SLOWING = 14;
    private static final double BEAT_FADE = 0.72;
    private static final int BEATS = 7;
    private static final double BEAT_DECAY_TICKS = 9;
    private static final int SECOND_BEAT_DELAY = 15;
    private static final double SECOND_BEAT_SHARE = 0.6;

    private static final Color SOUL_CORE = new Color(150, 196, 255, 70);
    private static final Color SOUL_EDGE = new Color(150, 196, 255, 0);
    private static final float SOUL_RADIUS = 150f;
    private static final double SOUL_PULSE = 0.035;
    private static final double SOUL_PULSE_SHARE = 0.2;

    private static final Color SHADE_CORE = new Color(10, 2, 8, 150);
    private static final Color SHADE_EDGE = new Color(10, 2, 8, 0);
    private static final int SHADE_X = WIDTH / 2;
    private static final int SHADE_Y = 380;
    private static final float SHADE_RADIUS = 300f;
    private static final double SHADE_SQUASH = 0.62;

    private static final float[] VIGNETTE_STOPS = {0f, 0.45f, 1f};
    private static final Color[] VIGNETTE_COLORS = {
        new Color(14, 0, 6, 0), new Color(20, 0, 8, 50), new Color(8, 0, 4, 240),
    };
    private static final float VIGNETTE_RADIUS = 620f;
    private static final int VIGNETTE_CENTER_Y = 300;
    private static final int TOP_SHADE_HEIGHT = 120;
    private static final Color TOP_SHADE = new Color(8, 0, 4, 210);
    private static final Color TOP_CLEAR = new Color(8, 0, 4, 0);

    private final List<Point> flames;
    private final Point soul;
    private final BufferedImage glow;
    private final BufferedImage vignette;

    /**
     * Creates the light for the hall.
     *
     * @param flames where each torch flame is, in hall pixels
     * @param soul   where the fallen wizard lies, in hall pixels; the cold light centres there
     */
    DeathLighting(List<Point> flames, Point soul) {
        this.flames = List.copyOf(flames);
        this.soul = new Point(soul);
        glow = new BufferedImage(WIDTH / BLOCK, HEIGHT / BLOCK, BufferedImage.TYPE_INT_ARGB);
        vignette = buildVignette();
    }

    /**
     * Returns how bright the glow behind the title is at a moment. It beats twice per
     * heartbeat ("lub-dub"); each heartbeat comes later and weaker than the last, and after a
     * few the glow settles at {@link #HEART_REST}.
     *
     * @param tick animation tick since the death screen opened
     * @return a brightness between {@link #HEART_REST} and 1
     */
    static double heartbeat(int tick) {
        double brightness = HEART_REST;
        int start = FIRST_BEAT;
        int interval = BEAT_INTERVAL;
        double strength = 1 - HEART_REST;
        for (int beat = 0; beat < BEATS && start <= tick; beat++) {
            int since = tick - start;
            brightness += strength * (pulse(since)
                    + SECOND_BEAT_SHARE * pulse(since - SECOND_BEAT_DELAY));
            start += interval;
            interval += BEAT_SLOWING;
            strength *= BEAT_FADE;
        }
        return Math.min(1, brightness);
    }

    /**
     * Darkens the hall, then draws the ember pools, the heartbeat glow and the soul light.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick since the death screen opened
     */
    void drawGlow(Graphics2D graphics, int tick) {
        graphics.setColor(WASH);
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        Graphics2D blocks = glow.createGraphics();
        try {
            blocks.setComposite(AlphaComposite.Clear);
            blocks.fillRect(0, 0, glow.getWidth(), glow.getHeight());
            blocks.setComposite(AlphaComposite.SrcOver);
            TitleLighting.paintPool(blocks, HEART_X, HEART_Y, HEART_RADIUS, HEART_CORE,
                    HEART_EDGE, heartbeat(tick));
            double soulPulse = 1 - SOUL_PULSE_SHARE + SOUL_PULSE_SHARE
                    * Math.sin(tick * SOUL_PULSE);
            TitleLighting.paintPool(blocks, soul.x, soul.y, SOUL_RADIUS, SOUL_CORE, SOUL_EDGE,
                    soulPulse);
            for (int index = 0; index < flames.size(); index++) {
                Point flame = flames.get(index);
                TitleLighting.paintPool(blocks, flame.x, flame.y, EMBER_RADIUS, EMBER_CORE,
                        EMBER_EDGE, embers(index, tick));
            }
        } finally {
            blocks.dispose();
        }
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(glow, 0, 0, WIDTH, HEIGHT, null);
    }

    /**
     * Draws each torch burned down to a stub of red flame, with grey smoke curling up from it.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void drawEmbers(Graphics2D graphics, int tick) {
        for (int index = 0; index < flames.size(); index++) {
            Point flame = flames.get(index);
            drawSmoke(graphics, flame, index, tick);
            int step = tick / FLAME_TICKS + index * FLAME_STAGGER;
            int height = FLAME_BASE_HEIGHT + FLAME_GROWTH[step % FLAME_GROWTH.length];
            int left = flame.x - FLAME_WIDTH * FLAME_PIXEL / 2;
            int bottom = flame.y + FLAME_SINK * FLAME_PIXEL;
            TitleLighting.fillColumn(graphics, FLAME_OUTER, left, bottom, FLAME_WIDTH, height);
            TitleLighting.fillColumn(graphics, FLAME_MIDDLE, left + FLAME_PIXEL, bottom,
                    FLAME_WIDTH - 2, height - 1);
            TitleLighting.fillColumn(graphics, FLAME_CORE, left + FLAME_PIXEL, bottom, 1,
                    height - 2);
        }
    }

    /**
     * Darkens a wide oval behind the results and the choices, so they read clearly.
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
     * Darkens the edges and the top of the screen with a deep red-black.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     */
    void drawVignette(Graphics2D graphics) {
        graphics.drawImage(vignette, 0, 0, null);
    }

    /** How brightly a torch's embers glow at a moment: low, and out of step with the other. */
    private static double embers(int torch, int tick) {
        double fast = Math.sin(tick * EMBER_FLICKER + torch * EMBER_PHASE);
        double slow = Math.sin(tick * EMBER_DRIFT + torch * EMBER_PHASE * 2);
        return EMBER_BASE + EMBER_SWING * fast * slow;
    }

    private static void drawSmoke(Graphics2D graphics, Point flame, int torch, int tick) {
        for (int puff = 0; puff < SMOKE_PUFFS; puff++) {
            double risen = (tick * SMOKE_SPEED + puff * SMOKE_RISE / (double) SMOKE_PUFFS
                    + torch * SMOKE_RISE / 2.0) % SMOKE_RISE;
            double progress = risen / SMOKE_RISE;
            int alpha = (int) Math.round(SMOKE_ALPHA * Math.sin(Math.PI * progress));
            if (alpha <= 0) {
                continue;
            }
            double sway = SMOKE_SWAY * progress
                    * Math.sin(tick * SMOKE_SWAY_RATE + puff + torch * EMBER_PHASE);
            int size = SMOKE_SIZE;
            if (progress > 0.5) {
                size = SMOKE_SIZE + GRID;
            }
            graphics.setColor(new Color(SMOKE.getRed(), SMOKE.getGreen(), SMOKE.getBlue(),
                    alpha));
            graphics.fillRect(snap(flame.x + sway - size / 2.0), snap(flame.y - risen), size,
                    size);
        }
    }

    private static double pulse(int since) {
        if (since < 0) {
            return 0;
        }
        return Math.exp(-since / BEAT_DECAY_TICKS);
    }

    private static int snap(double value) {
        int whole = (int) Math.floor(value);
        return whole - Math.floorMod(whole, GRID);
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
