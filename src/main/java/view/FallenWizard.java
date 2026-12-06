package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * The wizard on the death screen: he staggers and falls once, playing his death animation, then
 * lies still with his staff beside him. Every few seconds a pale ghost of him rises from the
 * body, sways and fades away. Drawn on the same grid as the title screen's wizard, so he falls
 * where that one stood.
 */
final class FallenWizard {
    /** Ticks each death frame stays on screen. */
    static final int TICKS_PER_FRAME = 10;

    private static final String DEATH_SHEET = "/sprites/wizard/Wizard-DEATH.png";
    private static final String IDLE_SHEET = "/sprites/wizard/Wizard-Idle.png";
    private static final int FRAME_SIZE = 100;
    /** The death frames draw the body at x 42..58, a pixel left of the idle frames. */
    private static final double BODY_CENTER_X = 50.5;
    private static final double IDLE_CENTER_X = 51.5;
    private static final int FEET_Y = 60;

    private static final Color SHADOW = new Color(0, 0, 0, 120);
    private static final int SHADOW_WIDTH = 132;
    private static final int SHADOW_HEIGHT = 14;
    private static final int SHADOW_SHIFT = 40;

    /** Ticks after the fall before the first ghost rises. */
    private static final int GHOST_DELAY = 30;
    private static final int GHOST_TICKS = 170;
    private static final int GHOST_PERIOD = 420;
    private static final int GHOST_RISE = 96;
    private static final double GHOST_SWAY = 10;
    private static final double GHOST_SWAY_RATE = 0.05;
    private static final float GHOST_ALPHA = 0.62f;
    private static final int GHOST_LIFT = 12;
    private static final int GHOST_RED = 172;
    private static final int GHOST_GREEN = 214;
    private static final int GHOST_BLUE = 255;
    private static final double GHOST_FLOOR = 0.72;
    /** How many sheet rows above the feet the ghost trails away over, into a wisp. */
    private static final double GHOST_TRAIL_ROWS = 16;
    private static final double GHOST_TRAIL_FLOOR = 0.05;

    private final SpriteSheet death = new SpriteSheet(DEATH_SHEET, FRAME_SIZE, FRAME_SIZE);
    private final BufferedImage ghost;
    private final int scale;

    /**
     * Loads the wizard's death frames and makes his ghost from his first idle frame.
     *
     * @param scale screen pixels per sheet pixel; at least 1
     * @throws IllegalStateException if a sprite sheet is missing or has an unexpected layout
     */
    FallenWizard(int scale) {
        this.scale = scale;
        this.ghost = paleCopy(new SpriteSheet(IDLE_SHEET, FRAME_SIZE, FRAME_SIZE).getFrame(0));
    }

    /**
     * Returns how long the fall takes.
     *
     * @return ticks from the first death frame until he lies still
     */
    int fallTicks() {
        return death.getFrameCount() * TICKS_PER_FRAME;
    }

    /**
     * Draws the wizard, falling or fallen, with his feet on a point.
     *
     * @param graphics where to draw
     * @param centerX  x his body is centred on before he falls
     * @param feetY    y of the ground he stands, then lies, on
     * @param tick     ticks since he started to fall; before 0 he stands on the first frame,
     *                 and from {@link #fallTicks()} on he lies on the last
     */
    void draw(Graphics2D graphics, int centerX, int feetY, int tick) {
        graphics.setColor(SHADOW);
        graphics.fillOval(centerX - SHADOW_WIDTH / 2 + SHADOW_SHIFT, feetY - SHADOW_HEIGHT / 2,
                SHADOW_WIDTH, SHADOW_HEIGHT);
        int frame = Math.max(0, Math.min(death.getFrameCount() - 1, tick / TICKS_PER_FRAME));
        drawFrame(graphics, death.getFrame(frame), centerX, BODY_CENTER_X, feetY);
    }

    /**
     * Draws his ghost rising out of the body, if one is rising at this moment.
     *
     * @param graphics where to draw
     * @param centerX  x his body was centred on before he fell
     * @param feetY    y of the ground he lies on
     * @param tick     ticks since he started to fall
     */
    void drawGhost(Graphics2D graphics, int centerX, int feetY, int tick) {
        int since = tick - fallTicks() - GHOST_DELAY;
        if (since < 0) {
            return;
        }
        int phase = since % GHOST_PERIOD;
        if (phase >= GHOST_TICKS) {
            return;
        }
        double progress = phase / (double) GHOST_TICKS;
        float alpha = (float) (GHOST_ALPHA * Math.sin(Math.PI * progress));
        int sway = (int) Math.round(GHOST_SWAY * Math.sin(since * GHOST_SWAY_RATE));
        int rise = (int) Math.round(GHOST_RISE * progress) + GHOST_LIFT;
        int gridded = rise - rise % TitleBackdrop.SCALE;
        Composite previous = graphics.getComposite();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        drawFrame(graphics, ghost, centerX + sway, IDLE_CENTER_X, feetY - gridded);
        graphics.setComposite(previous);
    }

    private void drawFrame(Graphics2D graphics, BufferedImage frame, int centerX,
                           double bodyCenterX, int feetY) {
        int left = (int) Math.round(centerX - bodyCenterX * scale);
        int top = feetY - FEET_Y * scale;
        int size = FRAME_SIZE * scale;
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(frame, left, top, size, size, null);
    }

    /**
     * A pale blue copy of a frame that keeps its shading but not its colours, and trails away
     * towards the feet like a wisp.
     */
    private static BufferedImage paleCopy(BufferedImage frame) {
        BufferedImage pale = new BufferedImage(frame.getWidth(), frame.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < frame.getHeight(); y++) {
            for (int x = 0; x < frame.getWidth(); x++) {
                int argb = frame.getRGB(x, y);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                double trail = Math.max(GHOST_TRAIL_FLOOR,
                        Math.min(1, (FEET_Y - y) / GHOST_TRAIL_ROWS));
                int alpha = (int) Math.round((argb >>> 24) * trail);
                double light = brightness(argb);
                double shade = GHOST_FLOOR + (1 - GHOST_FLOOR) * light;
                int red = (int) Math.round(GHOST_RED * shade);
                int green = (int) Math.round(GHOST_GREEN * shade);
                int blue = (int) Math.round(GHOST_BLUE * shade);
                pale.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
            }
        }
        return pale;
    }

    private static double brightness(int argb) {
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        return Math.max(red, Math.max(green, blue)) / 255.0;
    }
}
