package view;

import interface_adapter.drawing.DrawingViewModel;
import interface_adapter.drawing.DrawingViewModel.Path;
import interface_adapter.drawing.DrawingViewModel.State;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Paints the toned-down wand effect and its feedback in surface coordinates. A submitted
 * drawing's ink simply fades out. A drawing that does not become a spell fizzles instead: its
 * ink flashes red, shudders and crumbles into dashes while grey smoke rises from it and dull
 * embers drop away, and "FIZZLE!" pops up over it with the reason underneath. Other feedback,
 * such as a cancelled drawing, appears as a short toast near the bottom of the screen.
 */
public final class DrawingLayer {
    private static final long FADE_NANOS = 300_000_000L;
    private static final long FEEDBACK_NANOS = 1_600_000_000L;
    /** How long a fizzle shows, and how long its ink takes to crumble away. */
    static final long FIZZLE_NANOS = 1_200_000_000L;
    private static final long CRUMBLE_NANOS = 500_000_000L;
    private static final long FLASH_NANOS = 160_000_000L;
    private static final long SHAKE_NANOS = 280_000_000L;
    private static final double FIZZLE_TEXT_FADE_SHARE = 0.35;
    private static final int FIZZLE_RISE = 12;
    private static final int FIZZLE_SHAKE = 3;
    private static final int INK_JITTER = 3;
    private static final double JITTER_RATE = 37;
    private static final float DASH_ON_START = 12;
    private static final float DASH_ON_SHRINK = 9;
    private static final float DASH_OFF_START = 2;
    private static final float DASH_OFF_GROWTH = 12;
    private static final int PUFFS = 14;
    private static final int PUFF_POINT_STRIDE = 11;
    private static final double PUFF_RISE = 30;
    private static final double PUFF_SPREAD = 9;
    private static final int PUFF_START_SIZE = 6;
    private static final int PUFF_GROWTH = 10;
    private static final float PUFF_OPACITY = 0.6f;
    private static final int EMBERS = 10;
    private static final int EMBER_POINT_STRIDE = 17;
    private static final double EMBER_FALL = 34;
    private static final double EMBER_DRIFT = 8;
    private static final int EMBER_SIZE = 2;
    private static final int REASON_GAP = 24;
    private static final int SCREEN_EDGE = 16;
    private static final int PIXEL = 2;
    private static final Color ASH_INK = new Color(92, 80, 108);
    private static final Color ASH_HALO = new Color(48, 36, 60);
    private static final Color FLASH_INK = new Color(255, 96, 96);
    private static final Color SMOKE = new Color(96, 88, 112);
    private static final Color EMBER = new Color(214, 104, 64);
    static final Color FIZZLE_TEXT = new Color(240, 108, 124);
    private static final Color REASON_TEXT = new Color(255, 236, 200);
    private static final Color TEXT_OUTLINE = new Color(26, 14, 22);
    private static final Font FIZZLE_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 4);
    private static final Font REASON_FONT = GameFonts.text(GameFonts.TEXT_GRID * 2);
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final float OUTER_HALO_GAIN = 0.62f;
    private static final float INNER_HALO_GAIN = 0.78f;
    private static final int SPARKS = 20;
    private static final int SPARK_POINT_STRIDE = 13;
    private static final double SPARK_RATE = 1.4;
    private static final double SPARK_OFFSET = 0.233;
    private static final double SPARK_SIDE = 7 * 0.85;
    private static final double SPARK_RISE = 17 * 0.85;
    private static final float SPARK_OPACITY = 190 / 255f * 0.72f;
    private static final double SPARK_WAVE = 5;
    private static final double SPARK_SEED = 2.1;
    private static final int STAR_INTERVAL = 7;
    private static final int LARGE_SPARK_INTERVAL = 3;
    private static final int STAR_RADIUS = 3;
    private static final double TIP_RADIUS = 2.5;
    private static final double DOT_SEGMENT = 0.001;
    private static final Color SPARK_COLOR = new Color(210, 193, 255);
    private static final Color STAR_COLOR = new Color(243, 228, 255);
    private static final Color TIP_COLOR = new Color(255, 247, 226, 240);
    // The wand ink's colours, outermost halo to core; the tutorial's spell shapes share them.
    static final Color VIOLET = new Color(141, 64, 255);
    static final Color LAVENDER = new Color(161, 105, 255);
    static final Color ICE_BLUE = new Color(164, 224, 255);
    static final Color WHITE_INK = new Color(239, 249, 255);

    private final DrawingViewModel model;
    private final LongSupplier clock;
    private final FeedbackToast toast = new FeedbackToast();
    private State cached;
    private Path2D centreline;

    /**
     * Reads a drawing view model with the same clock used by its presenter.
     *
     * @param model source of drawing snapshots
     * @param clock monotonic time in nanoseconds
     * @throws NullPointerException if a collaborator is null
     */
    public DrawingLayer(DrawingViewModel model, LongSupplier clock) {
        this.model = Objects.requireNonNull(model);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Paints ink and feedback without mutating the caller's graphics state.
     *
     * @param graphics game-surface graphics
     * @param width drawable surface width in logical pixels
     * @param height drawable surface height in logical pixels
     */
    public void paint(Graphics2D graphics, int width, int height) {
        final State state = model.state();
        final long now = clock.getAsLong();
        final long messageAge = now - state.messageStarted();
        final boolean hasMessage = !state.message().isEmpty();
        final boolean live = !state.live().isEmpty();
        final boolean fizzling = state.fizzled() && hasMessage && messageAge < FIZZLE_NANOS;
        final boolean fading = !state.fizzled() && !state.fading().isEmpty()
                && now - state.fadeStarted() < FADE_NANOS;
        final boolean feedback = !state.fizzled() && hasMessage && messageAge < FEEDBACK_NANOS;
        if (!live && !fading && !fizzling && !feedback) {
            cached = null;
            centreline = null;
            return;
        }
        final Graphics2D ink = (Graphics2D) graphics.create();
        try {
            ink.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (live) {
                paintPaths(ink, state, state.live(), now, 1);
            } else if (fizzling) {
                paintFizzle(ink, state, messageAge, width, height);
            } else if (fading) {
                final float fade = 1 - (float) (now - state.fadeStarted()) / FADE_NANOS;
                paintPaths(ink, state, state.fading(), now, Math.min(1, fade));
            }
            if (feedback) {
                toast.draw(ink, state.message(), (double) messageAge / FEEDBACK_NANOS, width,
                        height);
            }
        } finally {
            ink.dispose();
        }
    }

    /**
     * Plays the fizzle of a drawing that did not become a spell: the ink crumbles, smoke and
     * embers leave it, and "FIZZLE!" with the reason pops up over where it was drawn.
     */
    private void paintFizzle(Graphics2D ink, State state, long age, int width, int height) {
        final List<Path> paths = state.fading();
        double centreX = width / 2.0;
        double centreY = height / 2.0;
        if (!paths.isEmpty()) {
            if (cached != state) {
                centreline = trace(paths);
                cached = state;
            }
            final Rectangle2D bounds = centreline.getBounds2D();
            centreX = bounds.getCenterX();
            centreY = bounds.getCenterY();
            if (age < CRUMBLE_NANOS) {
                paintCrumblingInk(ink, age);
            }
            paintSmoke(ink, paths, age);
        }
        paintFizzleText(ink, state.message(), age, centreX, centreY, width, height);
    }

    /**
     * Draws the ink breaking up: it flashes red, then turns to ash, shudders and splits into
     * ever shorter dashes as it fades.
     */
    private void paintCrumblingInk(Graphics2D ink, long age) {
        final double progress = (double) age / CRUMBLE_NANOS;
        final float opacity = (float) (1 - progress);
        final double jitter = INK_JITTER * (1 - progress);
        final double phase = age / NANOS_PER_SECOND * JITTER_RATE;
        final Graphics2D shaken = (Graphics2D) ink.create();
        try {
            shaken.translate(Math.round(Math.sin(phase) * jitter),
                    Math.round(Math.cos(phase * 1.3) * jitter));
            final float dashOn = (float) (DASH_ON_START - DASH_ON_SHRINK * progress);
            final float dashOff = (float) (DASH_OFF_START + DASH_OFF_GROWTH * progress);
            final float[] dashes = {dashOn, dashOff};
            shaken.setComposite(AlphaComposite.SrcOver.derive(0.35f * opacity));
            shaken.setColor(ASH_HALO);
            shaken.setStroke(new BasicStroke(8, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                    1, dashes, 0));
            shaken.draw(centreline);
            Color core = ASH_INK;
            if (age < FLASH_NANOS) {
                core = FLASH_INK;
            }
            shaken.setComposite(AlphaComposite.SrcOver.derive(0.9f * opacity));
            shaken.setColor(core);
            shaken.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                    1, dashes, 0));
            shaken.draw(centreline);
        } finally {
            shaken.dispose();
        }
    }

    /** Grey puffs rise and swell from points along the ink while dull embers drop away. */
    private static void paintSmoke(Graphics2D ink, List<Path> paths, long age) {
        final double progress = (double) age / FIZZLE_NANOS;
        final float fade = (float) (1 - progress);
        ink.setColor(SMOKE);
        ink.setComposite(AlphaComposite.SrcOver.derive(PUFF_OPACITY * fade));
        for (int index = 0; index < PUFFS; index++) {
            final Path stroke = paths.get(index % paths.size());
            final int point = index * PUFF_POINT_STRIDE % stroke.size();
            final double side = Math.sin(index * SPARK_SEED) * PUFF_SPREAD * progress;
            final int size = snap(PUFF_START_SIZE + PUFF_GROWTH * progress);
            final double x = stroke.horizontal(point) + side - size / 2.0;
            final double y = stroke.vertical(point) - PUFF_RISE * progress - size / 2.0;
            ink.fillRect(snap(x), snap(y), size, size);
        }
        ink.setColor(EMBER);
        ink.setComposite(AlphaComposite.SrcOver.derive(fade));
        for (int index = 0; index < EMBERS; index++) {
            final Path stroke = paths.get(index % paths.size());
            final int point = index * EMBER_POINT_STRIDE % stroke.size();
            final double drift = Math.cos(index * SPARK_SEED) * EMBER_DRIFT * progress;
            final double fall = EMBER_FALL * progress * progress;
            ink.fillRect(snap(stroke.horizontal(point) + drift),
                    snap(stroke.vertical(point) + fall), EMBER_SIZE, EMBER_SIZE);
        }
    }

    /**
     * Pops up "FIZZLE!" over the drawing, shaking at first, then rising and fading, with the
     * reason underneath. Both stay inside the screen however close to an edge it was drawn.
     */
    private static void paintFizzleText(Graphics2D ink, String reason, long age, double centreX,
                                        double centreY, int width, int height) {
        final double progress = (double) age / FIZZLE_NANOS;
        double opacity = 1;
        if (progress > 1 - FIZZLE_TEXT_FADE_SHARE) {
            opacity = (1 - progress) / FIZZLE_TEXT_FADE_SHARE;
        }
        int shake = 0;
        if (age < SHAKE_NANOS) {
            final int step = (int) (age / (SHAKE_NANOS / 8));
            shake = FIZZLE_SHAKE;
            if (step % 2 == 1) {
                shake = -FIZZLE_SHAKE;
            }
        }
        final String title = "FIZZLE!";
        final int halfWidth = Math.max(PixelText.width(ink, FIZZLE_FONT, title),
                PixelText.width(ink, REASON_FONT, reason)) / 2;
        final int x = (int) Math.round(clamp(centreX, SCREEN_EDGE + halfWidth,
                width - SCREEN_EDGE - halfWidth)) + shake;
        final int baseline = (int) Math.round(clamp(centreY, SCREEN_EDGE * 3,
                height - SCREEN_EDGE * 3) - FIZZLE_RISE * progress);
        final Graphics2D text = (Graphics2D) ink.create();
        try {
            text.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, opacity)));
            PixelText.drawCentered(text, FIZZLE_FONT, title, x, baseline, FIZZLE_TEXT,
                    TEXT_OUTLINE, PIXEL);
            PixelText.drawCentered(text, REASON_FONT, reason, x - shake,
                    baseline + REASON_GAP, REASON_TEXT, TEXT_OUTLINE, PIXEL);
        } finally {
            text.dispose();
        }
    }

    /** Keeps a value between two limits; the lower one wins if they cross. */
    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    /** Rounds a position or size to the 2 px pixel grid. */
    private static int snap(double value) {
        return (int) Math.round(value / PIXEL) * PIXEL;
    }

    private void paintPaths(Graphics2D ink, State state, List<Path> paths,
                            long now, float opacity) {
        if (cached != state) {
            centreline = trace(paths);
            cached = state;
        }
        // Nested translucent passes approximate the preview's softer halo without a pixel blur.
        outline(ink, VIOLET, 17, 0.08f * OUTER_HALO_GAIN * opacity);
        outline(ink, VIOLET, 12, 0.15f * OUTER_HALO_GAIN * opacity);
        outline(ink, VIOLET, 8, 0.21f * OUTER_HALO_GAIN * opacity);
        outline(ink, LAVENDER, 6, 0.33f * INNER_HALO_GAIN * opacity);
        outline(ink, ICE_BLUE, 4, 0.56f * opacity);
        outline(ink, WHITE_INK, 2, 0.94f * opacity);
        paintSparks(ink, paths, now, opacity);
        if (state.penDown()) {
            final Path path = paths.get(paths.size() - 1);
            final int tip = path.size() - 1;
            ink.setComposite(AlphaComposite.SrcOver);
            ink.setColor(TIP_COLOR);
            dot(ink, path.horizontal(tip), path.vertical(tip), TIP_RADIUS);
        }
    }

    private static Path2D trace(List<Path> paths) {
        final Path2D path = new Path2D.Double();
        for (Path stroke : paths) {
            double previousX = stroke.horizontal(0);
            double previousY = stroke.vertical(0);
            boolean spans = false;
            path.moveTo(previousX, previousY);
            for (int index = 1; index < stroke.size(); index++) {
                final double nextX = stroke.horizontal(index);
                final double nextY = stroke.vertical(index);
                if (nextX != previousX || nextY != previousY) {
                    path.lineTo(nextX, nextY);
                    spans = true;
                    previousX = nextX;
                    previousY = nextY;
                }
            }
            if (!spans) {
                path.lineTo(previousX + DOT_SEGMENT, previousY);
            }
        }
        return path;
    }

    private void outline(Graphics2D ink, Color color, float width, float opacity) {
        ink.setComposite(AlphaComposite.SrcOver.derive(opacity));
        ink.setColor(color);
        ink.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        ink.draw(centreline);
    }

    private static void paintSparks(Graphics2D ink, List<Path> paths, long now, float opacity) {
        ink.setStroke(new BasicStroke(1));
        final double time = now / NANOS_PER_SECOND;
        for (int index = 0; index < SPARKS; index++) {
            final Path stroke = paths.get(index % paths.size());
            final int point = index * SPARK_POINT_STRIDE % stroke.size();
            final double cycle = time * SPARK_RATE + index * SPARK_OFFSET;
            final double phase = cycle - Math.floor(cycle);
            final double x = stroke.horizontal(point)
                    + Math.sin(index * SPARK_SEED + phase * SPARK_WAVE) * SPARK_SIDE;
            final double y = stroke.vertical(point) - phase * SPARK_RISE;
            ink.setComposite(AlphaComposite.SrcOver.derive(
                    (1 - (float) phase) * opacity * SPARK_OPACITY));
            ink.setColor(SPARK_COLOR);
            double radius = 1;
            if (index % LARGE_SPARK_INTERVAL == 0) {
                radius++;
            }
            dot(ink, x, y, radius);
            if (index % STAR_INTERVAL == 0) {
                ink.setColor(STAR_COLOR);
                ink.draw(new Line2D.Double(x - STAR_RADIUS, y, x + STAR_RADIUS, y));
                ink.draw(new Line2D.Double(x, y - STAR_RADIUS, x, y + STAR_RADIUS));
            }
        }
    }

    private static void dot(Graphics2D ink, double x, double y, double radius) {
        ink.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
    }
}
