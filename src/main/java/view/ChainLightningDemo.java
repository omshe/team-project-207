package view;

import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Chain Lightning: the bolt leaps from the staff to the nearer slime and on to the one behind
 * it in the arena's gold-white artwork, and both flinch at once.
 */
final class ChainLightningDemo implements SpellDemo {
    /** A little slower than the arena's two ticks a pose, so the bolt can be seen. */
    private static final int TICKS_PER_POSE = 3;
    private static final double NEAR_SHARE = 0.6;
    private static final double FAR_SHARE = 0.88;
    /** The nearer slime stands further back on the floor, so the chain bends. */
    private static final int NEAR_RISE = 26;

    private final SpellPathRenderer renderer;
    private final DemoSlime near = new DemoSlime();
    private final DemoSlime far = new DemoSlime();

    /**
     * Creates the demo.
     *
     * @param renderer draws the lightning, as in the arena
     */
    ChainLightningDemo(SpellPathRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public CastingWizard.Motion motion() {
        return CastingWizard.Motion.THRUST;
    }

    @Override
    public void draw(Graphics2D graphics, DemoStage stage, int tick) {
        int strike = tick - motion().releaseTick();
        int nearFeet = stage.groundY() - NEAR_RISE;
        near.draw(graphics, stage.across(NEAR_SHARE), nearFeet, tick, strike);
        far.draw(graphics, stage.across(FAR_SHARE), stage.groundY(), tick, strike);
        if (strike < 0) {
            return;
        }
        int pose = strike / TICKS_PER_POSE;
        if (pose >= renderer.getFrameCount()) {
            return;
        }
        Point2D tip = stage.staffTip();
        List<SpellPathDisplayData.Point> path = List.of(
                new SpellPathDisplayData.Point(tip.getX(), tip.getY()),
                new SpellPathDisplayData.Point(stage.across(NEAR_SHARE),
                        nearFeet - DemoSlime.MIDDLE_HEIGHT),
                new SpellPathDisplayData.Point(stage.across(FAR_SHARE),
                        stage.groundY() - DemoSlime.MIDDLE_HEIGHT));
        renderer.draw(graphics, new SpellPathDisplayData(ProjectileDemo.DEMO_ID, path), pose);
    }
}
