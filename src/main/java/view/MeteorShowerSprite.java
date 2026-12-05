package view;

import interface_adapter.cast_spell.MeteorImpactDisplayData;
import interface_adapter.cast_spell.MeteorShowerDisplayData;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.util.Objects;

/** Draws the approved fixed-origin meteor artwork; descent and flashes never apply damage. */
public final class MeteorShowerSprite {
    private static final int FRAME_SIZE = 128;
    private static final int FRAME_COUNT = 4;
    private static final int FRAME_ORIGIN = FRAME_SIZE / 2;
    private static final int IMPACT_SIZE = 160;
    private static final int FLIGHT_TICKS_PER_FRAME = 5;
    private static final double DESCENT_TICKS = 43.2;
    private static final double DESCENT_X = 150;
    private static final double DESCENT_Y = 265;
    private static final int FULL_CIRCLE = 360;
    private static final int ARC_STEP = 10;
    private static final int ARC_SWEEP = 5;
    private static final int OUTLINE_WIDTH = 3;
    private static final Color OUTLINE = new Color(196, 137, 239);
    private final SpriteSheet flight;
    private final SpriteSheet impact;

    /**
     * Loads the two approved transparent strips once during app assembly.
     *
     * @throws IllegalStateException if a resource is missing or has an invalid layout
     */
    public MeteorShowerSprite() {
        this(new SpriteSheet("/sprites/spells/meteor_shower/meteor-flight.png",
                        FRAME_SIZE, FRAME_SIZE),
                new SpriteSheet("/sprites/spells/meteor_shower/meteor-impact.png",
                        FRAME_SIZE, FRAME_SIZE));
    }

    /**
     * Receives loaded strips without changing their padding or origins.
     *
     * @param flight non-null four-frame 128-pixel flight strip
     * @param impact non-null four-frame 128-pixel impact strip
     * @throws NullPointerException if a sheet is null
     * @throws IllegalStateException if the sheet frame count or dimensions are invalid
     */
    public MeteorShowerSprite(SpriteSheet flight, SpriteSheet impact) {
        this.flight = Objects.requireNonNull(flight);
        this.impact = Objects.requireNonNull(impact);
        validate(flight);
        validate(impact);
    }

    /**
     * Draws the fixed circle and currently descending stars in world coordinates.
     *
     * @param graphics already camera-translated graphics, left unchanged
     * @param shower immutable age, circle and landing values
     */
    public void drawShower(Graphics2D graphics, MeteorShowerDisplayData shower) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setColor(OUTLINE);
            copy.setStroke(new BasicStroke(OUTLINE_WIDTH));
            double radius = shower.getRadius();
            for (int angle = 0; angle < FULL_CIRCLE; angle += ARC_STEP) {
                copy.draw(new Arc2D.Double(shower.getCenterX() - radius,
                        shower.getCenterY() - radius, radius * 2, radius * 2,
                        angle, ARC_SWEEP, Arc2D.OPEN));
            }
            int index = 0;
            for (MeteorShowerDisplayData.Landing landing : shower.getLandings()) {
                double start = landing.getDueTick() - DESCENT_TICKS;
                double age = shower.getAgeTicks();
                if (age >= start && age < landing.getDueTick()) {
                    double progress = (age - start) / DESCENT_TICKS;
                    long frame = shower.getAgeTicks() / FLIGHT_TICKS_PER_FRAME + index;
                    draw(copy, flight, frame, landing.getX() - DESCENT_X * (1 - progress),
                            landing.getY() - DESCENT_Y * (1 - progress), FRAME_SIZE, 1);
                }
                index++;
            }
        } finally {
            copy.dispose();
        }
    }

    /**
     * Draws one retained impact pose without changing gameplay or the caller's graphics.
     *
     * @param graphics already camera-translated drawing surface
     * @param event captured landing coordinates
     * @param frame zero-based impact frame
     * @param opacity finite alpha between 0 and 1
     * @throws IndexOutOfBoundsException if frame is outside the strip
     * @throws IllegalArgumentException if opacity is invalid
     */
    public void drawImpact(Graphics2D graphics, MeteorImpactDisplayData event,
                           int frame, double opacity) {
        Objects.checkIndex(frame, FRAME_COUNT);
        if (!Double.isFinite(opacity) || opacity < 0 || opacity > 1) {
            throw new IllegalArgumentException("Impact opacity must be between zero and one");
        }
        draw(graphics, impact, frame, event.getX(), event.getY(), IMPACT_SIZE, opacity);
    }

    /**
     * Returns the number of impact poses.
     *
     * @return four approved impact frames
     */
    public int getImpactFrameCount() {
        return FRAME_COUNT;
    }

    private static void validate(SpriteSheet sheet) {
        if (sheet.getFrameCount() != FRAME_COUNT || sheet.getFrame(0).getWidth() != FRAME_SIZE
                || sheet.getFrame(0).getHeight() != FRAME_SIZE) {
            throw new IllegalStateException("Meteor strips need four 128-pixel square frames");
        }
    }

    private static void draw(Graphics2D graphics, SpriteSheet sheet, long frame,
                             double x, double y, int size, double opacity) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.translate(x, y);
            copy.scale((double) size / FRAME_SIZE, (double) size / FRAME_SIZE);
            copy.setComposite(AlphaComposite.SrcOver.derive((float) opacity));
            copy.drawImage(sheet.getFrame(frame), -FRAME_ORIGIN, -FRAME_ORIGIN, null);
        } finally {
            copy.dispose();
        }
    }
}
