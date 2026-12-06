package view;

import interface_adapter.cast_spell.ProjectileDisplayData;
import interface_adapter.cast_spell.ProjectileImpactDisplayData;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * A spell the wizard thrusts straight ahead, such as Fireball: it flies from the staff to a
 * slime in its arena artwork, bursts on it, and the slime flinches.
 */
final class ProjectileDemo implements SpellDemo {
    /** How far across the stage the slime stands. */
    static final double TARGET_SHARE = 0.82;
    /** How far the spell flies each tick, in screen pixels. */
    private static final double SPEED = 6;
    /** As in the arena's projectile layer. */
    private static final int TICKS_PER_IMPACT_FRAME = 5;
    /** The display data's identifier; the sprites draw the same whatever it is. */
    static final String DEMO_ID = "tutorial";
    /** The display data's hitbox size; the sprites draw their own art's size. */
    static final double HITBOX = 0;

    private final ProjectileSprite sprite;
    private final DemoSlime slime = new DemoSlime();

    /**
     * Creates the demo.
     *
     * @param sprite draws the spell's flight and impact, as in the arena
     */
    ProjectileDemo(ProjectileSprite sprite) {
        this.sprite = sprite;
    }

    @Override
    public CastingWizard.Motion motion() {
        return CastingWizard.Motion.THRUST;
    }

    @Override
    public void draw(Graphics2D graphics, DemoStage stage, int tick) {
        Point2D start = stage.staffTip();
        Point2D target = target(stage);
        int release = motion().releaseTick();
        int hit = hitTick(stage);
        slime.draw(graphics, target.getX(), stage.groundY(), tick, tick - hit);
        if (tick >= release && tick < hit) {
            double progress = (tick - release) / (double) (hit - release);
            double x = start.getX() + (target.getX() - start.getX()) * progress;
            double y = start.getY() + (target.getY() - start.getY()) * progress;
            double angle = Math.atan2(target.getY() - start.getY(),
                    target.getX() - start.getX());
            sprite.drawFlight(graphics, new ProjectileDisplayData(DEMO_ID, x, y, HITBOX, HITBOX,
                    angle), tick);
        } else if (tick >= hit) {
            int frame = (tick - hit) / TICKS_PER_IMPACT_FRAME;
            if (frame < sprite.getImpactFrameCount()) {
                sprite.drawImpact(graphics, new ProjectileImpactDisplayData(DEMO_ID,
                        target.getX(), target.getY()), frame);
            }
        }
    }

    /**
     * Returns when the spell reaches the slime.
     *
     * @param stage the stage it is drawn on
     * @return ticks after the loop starts; after the motion's release tick
     */
    int hitTick(DemoStage stage) {
        double distance = stage.staffTip().distance(target(stage));
        return motion().releaseTick() + Math.max(1, (int) Math.ceil(distance / SPEED));
    }

    /**
     * Returns where the spell hits: the middle of the slime.
     *
     * @param stage the stage it is drawn on
     * @return the screen point it flies to
     */
    Point2D target(DemoStage stage) {
        return new Point2D.Double(stage.across(TARGET_SHARE),
                stage.groundY() - DemoSlime.MIDDLE_HEIGHT);
    }
}
