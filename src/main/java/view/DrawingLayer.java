package view;

import interface_adapter.drawing.DrawingViewModel;
import interface_adapter.drawing.DrawingViewModel.Path;
import interface_adapter.drawing.DrawingViewModel.State;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Paints the toned-down wand effect and brief capture feedback in surface coordinates. */
public final class DrawingLayer {
    private static final long FADE_NANOS = 300_000_000L;
    private static final long FEEDBACK_NANOS = 1_000_000_000L;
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
    private static final int MARGIN = 12;
    private static final int LABEL_PADDING = 5;
    private static final Color SPARK_COLOR = new Color(210, 193, 255);
    private static final Color STAR_COLOR = new Color(243, 228, 255);
    private static final Color TIP_COLOR = new Color(255, 247, 226, 240);
    private static final Color LABEL_BACKGROUND = new Color(15, 11, 23, 215);
    private static final Color VIOLET = new Color(141, 64, 255);
    private static final Color LAVENDER = new Color(161, 105, 255);
    private static final Color ICE_BLUE = new Color(164, 224, 255);
    private static final Color WHITE_INK = new Color(239, 249, 255);

    private final DrawingViewModel model;
    private final LongSupplier clock;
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
     * @param height drawable surface height in logical pixels
     */
    public void paint(Graphics2D graphics, int height) {
        final State state = model.state();
        final long now = clock.getAsLong();
        final boolean live = !state.live().isEmpty();
        final boolean fading = !state.fading().isEmpty() && now - state.fadeStarted() < FADE_NANOS;
        final boolean feedback = !state.message().isEmpty()
                && now - state.messageStarted() < FEEDBACK_NANOS;
        if (!live && !fading && !feedback) {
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
            } else if (fading) {
                final float fade = 1 - (float) (now - state.fadeStarted()) / FADE_NANOS;
                paintPaths(ink, state, state.fading(), now, Math.min(1, fade));
            }
            if (feedback) {
                paintFeedback(ink, height, state.message());
            }
        } finally {
            ink.dispose();
        }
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

    private static void paintFeedback(Graphics2D ink, int height, String message) {
        ink.setComposite(AlphaComposite.SrcOver);
        final FontMetrics metrics = ink.getFontMetrics();
        final int top = height - MARGIN - metrics.getHeight() - LABEL_PADDING * 2;
        ink.setColor(LABEL_BACKGROUND);
        ink.fillRoundRect(MARGIN, top, metrics.stringWidth(message) + LABEL_PADDING * 2,
                metrics.getHeight() + LABEL_PADDING * 2, MARGIN, MARGIN);
        ink.setColor(WHITE_INK);
        ink.drawString(message, MARGIN + LABEL_PADDING, top + LABEL_PADDING + metrics.getAscent());
    }
}
