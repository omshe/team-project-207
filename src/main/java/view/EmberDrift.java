package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Sparks rising through the title screen: warm embers and cool motes of magic that drift up,
 * sway, and fade in and out. Every spark is a square on the hall's two-pixel grid, and the
 * same sparks follow the same paths every time, so the screen looks the same at a given tick.
 */
final class EmberDrift {
    private static final int WIDTH = TitleBackdrop.WIDTH;
    private static final int HEIGHT = TitleBackdrop.HEIGHT;
    private static final int GRID = TitleBackdrop.SCALE;

    private static final int SPARKS = 56;
    private static final long SEED = 207L;
    private static final double MIN_SPEED = 0.25;
    private static final double SPEED_RANGE = 0.55;
    private static final double MIN_SWAY = 4;
    private static final double SWAY_RANGE = 12;
    private static final double SWAY_RATE = 0.025;
    private static final int TRAVEL = HEIGHT + 60;
    private static final int SMALL = 2;
    private static final int LARGE = 4;
    private static final double LARGE_SHARE = 0.4;
    private static final double WARM_SHARE = 0.55;
    private static final int MAX_ALPHA = 240;
    private static final Color[] WARM = {new Color(255, 196, 92), new Color(255, 132, 48)};
    private static final Color[] MAGIC = {new Color(150, 232, 255), new Color(196, 150, 255)};

    private final double[] xs = new double[SPARKS];
    private final double[] speeds = new double[SPARKS];
    private final double[] sways = new double[SPARKS];
    private final double[] phases = new double[SPARKS];
    private final int[] offsets = new int[SPARKS];
    private final int[] sizes = new int[SPARKS];
    private final Color[] colors = new Color[SPARKS];

    /** Scatters the sparks. */
    EmberDrift() {
        Random random = new Random(SEED);
        for (int spark = 0; spark < SPARKS; spark++) {
            xs[spark] = random.nextInt(WIDTH);
            speeds[spark] = MIN_SPEED + random.nextDouble() * SPEED_RANGE;
            sways[spark] = MIN_SWAY + random.nextDouble() * SWAY_RANGE;
            phases[spark] = random.nextDouble() * Math.PI * 2;
            offsets[spark] = random.nextInt(TRAVEL);
            sizes[spark] = SMALL;
            if (random.nextDouble() < LARGE_SHARE) {
                sizes[spark] = LARGE;
            }
            Color[] palette = MAGIC;
            if (random.nextDouble() < WARM_SHARE) {
                palette = WARM;
            }
            colors[spark] = palette[random.nextInt(palette.length)];
        }
    }

    /**
     * Draws every spark where it is at a moment.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void draw(Graphics2D graphics, int tick) {
        for (int spark = 0; spark < SPARKS; spark++) {
            double risen = (tick * speeds[spark] + offsets[spark]) % TRAVEL;
            double progress = risen / TRAVEL;
            int y = snap(HEIGHT - risen);
            int x = snap(xs[spark] + sways[spark] * Math.sin(tick * SWAY_RATE + phases[spark]));
            int alpha = (int) Math.round(MAX_ALPHA * Math.sin(Math.PI * progress));
            if (alpha <= 0) {
                continue;
            }
            Color color = colors[spark];
            graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                    alpha));
            graphics.fillRect(x, y, sizes[spark], sizes[spark]);
        }
    }

    private static int snap(double value) {
        int whole = (int) Math.floor(value);
        return whole - Math.floorMod(whole, GRID);
    }
}
