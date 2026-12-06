package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The mist rolling along the bottom of the title screen: a bank behind the figures and lighter
 * wisps in front of them, each drifting sideways at its own pace. Each layer is a strip of
 * puffy blobs with lit tops, painted once in four-pixel blocks, then scrolled, wrapped around
 * and drawn see-through. The title's mist is violet; {@link #crimson()} makes the death
 * screen's blood-red one.
 */
final class FogBank {
    private static final int WIDTH = TitleBackdrop.WIDTH;
    private static final int HEIGHT = TitleBackdrop.HEIGHT;
    private static final int BLOCK = TitleLighting.BLOCK;

    private static final int BACK_TOP = 572;
    private static final int BACK_RISE = 56;
    private static final double BACK_SPEED = 0.25;
    private static final float BACK_ALPHA = 0.62f;
    private static final Color BACK_BODY = new Color(76, 66, 120);
    private static final Color BACK_RIM = new Color(126, 114, 176);
    private static final long BACK_SEED = 17L;

    private static final int FRONT_TOP = 616;
    private static final int FRONT_RISE = 40;
    private static final double FRONT_SPEED = 0.6;
    private static final float FRONT_ALPHA = 0.5f;
    private static final Color FRONT_BODY = new Color(132, 120, 184);
    private static final Color FRONT_RIM = new Color(190, 180, 230);
    private static final long FRONT_SEED = 29L;

    private static final Layer BACK = new Layer(BACK_TOP, BACK_RISE, BACK_SPEED, BACK_ALPHA,
            BACK_BODY, BACK_RIM, BACK_SEED);
    private static final Layer FRONT = new Layer(FRONT_TOP, FRONT_RISE, FRONT_SPEED,
            FRONT_ALPHA, FRONT_BODY, FRONT_RIM, FRONT_SEED);

    private static final float CRIMSON_BACK_ALPHA = 0.7f;
    private static final Color CRIMSON_BACK_BODY = new Color(64, 14, 30);
    private static final Color CRIMSON_BACK_RIM = new Color(112, 34, 52);
    private static final float CRIMSON_FRONT_ALPHA = 0.5f;
    private static final Color CRIMSON_FRONT_BODY = new Color(104, 30, 46);
    private static final Color CRIMSON_FRONT_RIM = new Color(164, 64, 78);
    private static final Layer CRIMSON_BACK = new Layer(BACK_TOP, BACK_RISE, BACK_SPEED,
            CRIMSON_BACK_ALPHA, CRIMSON_BACK_BODY, CRIMSON_BACK_RIM, BACK_SEED);
    private static final Layer CRIMSON_FRONT = new Layer(FRONT_TOP, FRONT_RISE, FRONT_SPEED,
            CRIMSON_FRONT_ALPHA, CRIMSON_FRONT_BODY, CRIMSON_FRONT_RIM, FRONT_SEED);

    private static final int PUFFS = 18;
    private static final int PUFF_MIN_RADIUS = 6;
    private static final int PUFF_RADIUS_RANGE = 8;
    /** How much of a puff's radius rises above the layer's flat top, in quarters. */
    private static final int PUFF_BULGE_QUARTERS = 3;
    private static final int QUARTERS = 4;
    private static final int RIM = 1;

    private final Layer backLayer;
    private final Layer frontLayer;
    private final BufferedImage back;
    private final BufferedImage front;

    /** Paints both strips of the title screen's violet mist. */
    FogBank() {
        this(BACK, FRONT);
    }

    private FogBank(Layer backLayer, Layer frontLayer) {
        this.backLayer = backLayer;
        this.frontLayer = frontLayer;
        back = paint(backLayer);
        front = paint(frontLayer);
    }

    /**
     * Paints a blood-red mist that rolls the same way as the title screen's.
     *
     * @return the death screen's mist
     */
    static FogBank crimson() {
        return new FogBank(CRIMSON_BACK, CRIMSON_FRONT);
    }

    /**
     * Draws the bank that sits behind the figures.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void drawBack(Graphics2D graphics, int tick) {
        draw(graphics, back, backLayer, tick);
    }

    /**
     * Draws the wisps that drift in front of the figures.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void drawFront(Graphics2D graphics, int tick) {
        draw(graphics, front, frontLayer, tick);
    }

    private static void draw(Graphics2D graphics, BufferedImage strip, Layer layer, int tick) {
        int offset = (int) Math.floor(tick * layer.speed) % WIDTH;
        int snapped = offset - offset % BLOCK;
        int top = layer.top - layer.rise;
        int height = strip.getHeight() * BLOCK;
        Composite previous = graphics.getComposite();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, layer.alpha));
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(strip, -snapped, top, WIDTH, height, null);
        graphics.drawImage(strip, WIDTH - snapped, top, WIDTH, height, null);
        graphics.setComposite(previous);
    }

    /**
     * Paints a strip, in solid colours so overlapping puffs don't darken each other, that
     * joins up seamlessly when two copies sit side by side.
     */
    private static BufferedImage paint(Layer layer) {
        int width = WIDTH / BLOCK;
        int top = layer.top - layer.rise;
        int height = (HEIGHT - top + BLOCK - 1) / BLOCK;
        int body = layer.rise / BLOCK;
        BufferedImage strip = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = strip.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            Random random = new Random(layer.seed);
            int[] xs = new int[PUFFS];
            int[] radii = new int[PUFFS];
            for (int puff = 0; puff < PUFFS; puff++) {
                xs[puff] = random.nextInt(width);
                radii[puff] = PUFF_MIN_RADIUS + random.nextInt(PUFF_RADIUS_RANGE);
            }
            // The lit rim first, then the body over it one block lower, so each puff keeps a
            // bright top edge.
            paintPuffs(graphics, xs, radii, body, width, height, layer.rim, 0);
            paintPuffs(graphics, xs, radii, body, width, height, layer.body, RIM);
        } finally {
            graphics.dispose();
        }
        return strip;
    }

    private static void paintPuffs(Graphics2D graphics, int[] xs, int[] radii, int body,
                                   int width, int height, Color color, int drop) {
        graphics.setColor(color);
        graphics.fillRect(0, body + drop, width, height - body - drop);
        for (int puff = 0; puff < xs.length; puff++) {
            int radius = radii[puff];
            int top = body - radius * PUFF_BULGE_QUARTERS / QUARTERS + drop;
            // Each puff is drawn three times so it wraps across both ends of the strip.
            for (int shift = -width; shift <= width; shift += width) {
                graphics.fillOval(xs[puff] - radius + shift, top, radius * 2, radius * 2);
            }
        }
    }

    /** One drifting layer: where its flat top sits, how high its puffs rise, and its look. */
    private static final class Layer {
        private final int top;
        private final int rise;
        private final double speed;
        private final float alpha;
        private final Color body;
        private final Color rim;
        private final long seed;

        private Layer(int top, int rise, double speed, float alpha, Color body, Color rim,
                      long seed) {
            this.top = top;
            this.rise = rise;
            this.speed = speed;
            this.alpha = alpha;
            this.body = body;
            this.rim = rim;
            this.seed = seed;
        }
    }
}
