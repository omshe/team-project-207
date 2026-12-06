package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.ProjectileDisplayData;
import interface_adapter.cast_spell.ProjectileImpactDisplayData;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks when and where the tutorial's thrown spell flies and bursts. */
class ProjectileDemoTest {
    static final DemoStage STAGE = new DemoStage(new Rectangle(0, 0, 236, 116), 104,
            new Point2D.Double(99, 80));
    private static final int IMPACT_FRAMES = 3;
    private static final int TICKS_PER_IMPACT_FRAME = 5;

    private final RecordingSprite sprite = new RecordingSprite(IMPACT_FRAMES);
    private final ProjectileDemo demo = new ProjectileDemo(sprite);

    @Test
    void nothingFliesBeforeTheStaffThrusts() {
        for (int tick = 0; tick < demo.motion().releaseTick(); tick++) {
            draw(demo, tick);
        }

        assertTrue(sprite.flights.isEmpty());
        assertTrue(sprite.impacts.isEmpty());
    }

    @Test
    void fliesFromTheStaffTipTowardTheSlime() {
        int release = demo.motion().releaseTick();
        int hit = demo.hitTick(STAGE);
        draw(demo, release);
        draw(demo, (release + hit) / 2);
        draw(demo, hit - 1);

        assertEquals(STAGE.staffTip().getX(), sprite.flights.get(0).getCenterX(), 0.001);
        assertEquals(STAGE.staffTip().getY(), sprite.flights.get(0).getCenterY(), 0.001);
        assertTrue(sprite.flights.get(1).getCenterX() > sprite.flights.get(0).getCenterX());
        assertTrue(sprite.flights.get(2).getCenterX() > sprite.flights.get(1).getCenterX());
        assertTrue(sprite.flights.get(2).getCenterX() < demo.target(STAGE).getX());
        assertTrue(hit > release, "the spell takes time to arrive");
    }

    @Test
    void burstsOnTheSlimeOnceThenStops() {
        int hit = demo.hitTick(STAGE);
        for (int tick = hit; tick < SpellCard.LOOP_TICKS; tick++) {
            draw(demo, tick);
        }

        assertEquals(IMPACT_FRAMES * TICKS_PER_IMPACT_FRAME, sprite.impacts.size());
        assertEquals(List.of(0, 0, 0, 0, 0, 1), sprite.frames.subList(0, 6));
        assertEquals(demo.target(STAGE).getX(), sprite.impacts.get(0).getCenterX(), 0.001);
        assertEquals(STAGE.groundY() - DemoSlime.MIDDLE_HEIGHT,
                sprite.impacts.get(0).getCenterY(), 0.001);
        assertTrue(sprite.flights.isEmpty(), "nothing flies once it has burst");
    }

    static void draw(SpellDemo demo, int tick) {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            demo.draw(graphics, STAGE, tick);
        } finally {
            graphics.dispose();
        }
    }

    /** Records what it is asked to draw instead of drawing it. */
    static final class RecordingSprite implements ProjectileSprite {
        final List<ProjectileDisplayData> flights = new ArrayList<>();
        final List<ProjectileImpactDisplayData> impacts = new ArrayList<>();
        final List<Integer> frames = new ArrayList<>();
        private final int impactFrames;

        RecordingSprite(int impactFrames) {
            this.impactFrames = impactFrames;
        }

        @Override
        public void drawFlight(Graphics2D graphics, ProjectileDisplayData projectile,
                               long animationTick) {
            flights.add(projectile);
        }

        @Override
        public void drawImpact(Graphics2D graphics, ProjectileImpactDisplayData impact,
                               int frameIndex) {
            impacts.add(impact);
            frames.add(frameIndex);
        }

        @Override
        public int getImpactFrameCount() {
            return impactFrames;
        }
    }
}
