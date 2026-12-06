package view;

import interface_adapter.cast_spell.MeteorImpactDisplayData;
import interface_adapter.cast_spell.MeteorShowerDisplayData;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Meteor Shower: the wizard raises the staff, the shower's circle marks the ground around two
 * slimes, and meteors in the arena's artwork rain into it one after another. A slime flinches
 * whenever one lands on it. The artwork is drawn smaller than in the arena so the circle fits
 * on the card.
 */
final class MeteorShowerDemo implements SpellDemo {
    /** How large the meteor artwork is drawn, compared with the arena. */
    private static final double SCALE = 0.4;
    private static final double CENTER_SHARE = 0.68;
    /** How far above the ground the circle's centre is, in screen pixels. */
    private static final int CENTER_RISE = 40;
    /** The circle's radius on screen. */
    private static final double RADIUS = 44;
    /** Where each meteor lands, as screen offsets from the circle's centre. */
    private static final int[][] LANDINGS = {
        {-22, 14}, {24, -8}, {-4, -24}, {-26, 20}, {18, -2}, {6, 26},
    };
    /** When the first meteor lands, in ticks after the staff flares. */
    private static final int FIRST_LANDING = 44;
    private static final int LANDING_GAP = 8;
    /** The impact's poses and fade, as in the arena's meteor layer. */
    private static final int[] POSE_START = {0, 7, 14, 22};
    private static final double IMPACT_TICKS = 28.8;
    private static final double FADE_TICKS = 8.4;
    /** A landing this close to a slime's middle, in screen pixels, makes it flinch. */
    private static final double HIT_REACH = 30;
    /** The slimes' places, as offsets of their feet from the circle's centre. */
    private static final int BACK_X = 22;
    private static final int BACK_FEET = 8;
    private static final int FRONT_X = -20;
    private static final int FRONT_FEET = 30;

    private final MeteorShowerSprite sprite;
    private final DemoSlime back = new DemoSlime();
    private final DemoSlime front = new DemoSlime();

    /**
     * Creates the demo.
     *
     * @param sprite draws the circle, the falling meteors and their impacts, as in the arena
     */
    MeteorShowerDemo(MeteorShowerSprite sprite) {
        this.sprite = sprite;
    }

    @Override
    public CastingWizard.Motion motion() {
        return CastingWizard.Motion.RAISE;
    }

    @Override
    public void draw(Graphics2D graphics, DemoStage stage, int tick) {
        double centerX = stage.across(CENTER_SHARE);
        int centerY = stage.groundY() - CENTER_RISE;
        int age = tick - motion().releaseTick();
        // The slime further back is drawn first, so the nearer one stands in front of it.
        back.draw(graphics, centerX + BACK_X, centerY + BACK_FEET, tick,
                ticksSinceHit(BACK_X, BACK_FEET, age));
        front.draw(graphics, centerX + FRONT_X, centerY + FRONT_FEET, tick,
                ticksSinceHit(FRONT_X, FRONT_FEET, age));
        if (age < 0 || age >= lastLanding() + IMPACT_TICKS) {
            return;
        }
        Graphics2D art = (Graphics2D) graphics.create();
        try {
            art.translate(centerX, centerY);
            art.scale(SCALE, SCALE);
            sprite.drawShower(art, shower(age));
            for (int index = 0; index < LANDINGS.length; index++) {
                drawImpact(art, index, age - landingTick(index));
            }
        } finally {
            art.dispose();
        }
    }

    /**
     * Returns how long ago a meteor last landed on a slime.
     *
     * @param slimeX    the slime's x, as an offset from the circle's centre
     * @param slimeFeet its feet's y, as an offset from the circle's centre
     * @param age       ticks since the staff flared
     * @return ticks since the latest landing on it; -1 if none has landed on it yet
     */
    private static int ticksSinceHit(int slimeX, int slimeFeet, int age) {
        int middleY = slimeFeet - DemoSlime.MIDDLE_HEIGHT;
        int sinceHit = -1;
        for (int index = 0; index < LANDINGS.length; index++) {
            double reach = Math.hypot(LANDINGS[index][0] - slimeX, LANDINGS[index][1] - middleY);
            if (landingTick(index) <= age && reach < HIT_REACH) {
                sinceHit = age - landingTick(index);
            }
        }
        return sinceHit;
    }

    private void drawImpact(Graphics2D art, int index, int sinceLanding) {
        if (sinceLanding < 0 || sinceLanding >= IMPACT_TICKS) {
            return;
        }
        int pose = 0;
        while (pose + 1 < POSE_START.length && POSE_START[pose + 1] <= sinceLanding) {
            pose++;
        }
        double opacity = Math.min(1, Math.max(0, (IMPACT_TICKS - sinceLanding) / FADE_TICKS));
        sprite.drawImpact(art, new MeteorImpactDisplayData(0, LANDINGS[index][0] / SCALE,
                LANDINGS[index][1] / SCALE), pose, opacity);
    }

    private static MeteorShowerDisplayData shower(int age) {
        List<MeteorShowerDisplayData.Landing> landings = new ArrayList<>();
        for (int index = 0; index < LANDINGS.length; index++) {
            landings.add(new MeteorShowerDisplayData.Landing(LANDINGS[index][0] / SCALE,
                    LANDINGS[index][1] / SCALE, landingTick(index)));
        }
        return new MeteorShowerDisplayData(0, 0, 0, RADIUS / SCALE, age, landings);
    }

    private static int landingTick(int index) {
        return FIRST_LANDING + index * LANDING_GAP;
    }

    private static int lastLanding() {
        return landingTick(LANDINGS.length - 1);
    }
}
