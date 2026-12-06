package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Ash drifting down through the death screen, the opposite of the title screen's rising
 * sparks: grey flakes that flutter from side to side as they fall, with a few dying red embers
 * among them. Every flake is a square on the hall's two-pixel grid, and the same flakes follow
 * the same paths every time, so the screen looks the same at a given tick.
 */
final class AshFall {
    private static final int WIDTH = TitleBackdrop.WIDTH;
    private static final int HEIGHT = TitleBackdrop.HEIGHT;
    private static final int GRID = TitleBackdrop.SCALE;

    private static final int FLAKES = 64;
    private static final long SEED = 404L;
    private static final double MIN_SPEED = 0.18;
    private static final double SPEED_RANGE = 0.42;
    private static final double MIN_FLUTTER = 6;
    private static final double FLUTTER_RANGE = 14;
    private static final double MIN_FLUTTER_RATE = 0.02;
    private static final double FLUTTER_RATE_RANGE = 0.03;
    private static final int TRAVEL = HEIGHT + 40;
    private static final int SMALL = 2;
    private static final int LARGE = 4;
    private static final double LARGE_SHARE = 0.3;
    private static final double EMBER_SHARE = 0.18;
    private static final int MAX_ALPHA = 210;
    private static final Color[] ASH = {
        new Color(168, 156, 166), new Color(122, 110, 124), new Color(204, 194, 200),
    };
    private static final Color[] EMBERS = {new Color(232, 82, 48), new Color(255, 140, 70)};

    private final double[] xs = new double[FLAKES];
    private final double[] speeds = new double[FLAKES];
    private final double[] flutters = new double[FLAKES];
    private final double[] rates = new double[FLAKES];
    private final double[] phases = new double[FLAKES];
    private final int[] offsets = new int[FLAKES];
    private final int[] sizes = new int[FLAKES];
    private final Color[] colors = new Color[FLAKES];

    /** Scatters the flakes. */
    AshFall() {
        Random random = new Random(SEED);
        for (int flake = 0; flake < FLAKES; flake++) {
            xs[flake] = random.nextInt(WIDTH);
            speeds[flake] = MIN_SPEED + random.nextDouble() * SPEED_RANGE;
            flutters[flake] = MIN_FLUTTER + random.nextDouble() * FLUTTER_RANGE;
            rates[flake] = MIN_FLUTTER_RATE + random.nextDouble() * FLUTTER_RATE_RANGE;
            phases[flake] = random.nextDouble() * Math.PI * 2;
            offsets[flake] = random.nextInt(TRAVEL);
            sizes[flake] = SMALL;
            if (random.nextDouble() < LARGE_SHARE) {
                sizes[flake] = LARGE;
            }
            Color[] palette = ASH;
            if (random.nextDouble() < EMBER_SHARE) {
                palette = EMBERS;
            }
            colors[flake] = palette[random.nextInt(palette.length)];
        }
    }

    /**
     * Draws every flake where it is at a moment.
     *
     * @param graphics where to draw, with the hall's top-left corner at the origin
     * @param tick     animation tick
     */
    void draw(Graphics2D graphics, int tick) {
        for (int flake = 0; flake < FLAKES; flake++) {
            double fallen = (tick * speeds[flake] + offsets[flake]) % TRAVEL;
            double progress = fallen / TRAVEL;
            int y = snap(fallen - (TRAVEL - HEIGHT));
            int x = snap(xs[flake] + flutters[flake]
                    * Math.sin(tick * rates[flake] + phases[flake]));
            int alpha = (int) Math.round(MAX_ALPHA * Math.sin(Math.PI * progress));
            if (alpha <= 0) {
                continue;
            }
            Color color = colors[flake];
            graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                    alpha));
            graphics.fillRect(x, y, sizes[flake], sizes[flake]);
        }
    }

    private static int snap(double value) {
        int whole = (int) Math.floor(value);
        return whole - Math.floorMod(whole, GRID);
    }
}
