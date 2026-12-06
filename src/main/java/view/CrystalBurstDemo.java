package view;

import interface_adapter.cast_spell.ProjectileDisplayData;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * Crystal Burst: the crystal flies at a slime and shatters on it, and three shards fan out
 * forward past it, as in the arena.
 */
final class CrystalBurstDemo implements SpellDemo {
    /** Shards per burst, as in the arena. */
    private static final int SHARDS = 3;
    /** The angle between neighbouring shards, in radians. */
    private static final double FAN_STEP = 0.35;
    private static final double SHARD_SPEED = 5;
    /** How long shards are drawn after the burst; they leave the stage before then. */
    private static final int SHARD_TICKS = 40;

    private final ProjectileDemo crystal;
    private final ProjectileSprite shard;

    /**
     * Creates the demo.
     *
     * @param crystal the crystal's flight and burst on the slime
     * @param shard   draws a shard's flight, as in the arena
     */
    CrystalBurstDemo(ProjectileDemo crystal, ProjectileSprite shard) {
        this.crystal = crystal;
        this.shard = shard;
    }

    @Override
    public CastingWizard.Motion motion() {
        return crystal.motion();
    }

    @Override
    public void draw(Graphics2D graphics, DemoStage stage, int tick) {
        crystal.draw(graphics, stage, tick);
        int age = tick - crystal.hitTick(stage);
        if (age < 0 || age >= SHARD_TICKS) {
            return;
        }
        Point2D burst = crystal.target(stage);
        for (int index = 0; index < SHARDS; index++) {
            double angle = (index - (SHARDS - 1) / 2.0) * FAN_STEP;
            double x = burst.getX() + Math.cos(angle) * SHARD_SPEED * age;
            double y = burst.getY() + Math.sin(angle) * SHARD_SPEED * age;
            shard.drawFlight(graphics, new ProjectileDisplayData(ProjectileDemo.DEMO_ID, x, y,
                    ProjectileDemo.HITBOX, ProjectileDemo.HITBOX, angle), tick);
        }
    }
}
