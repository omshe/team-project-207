package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.ProjectileDisplayData;
import org.junit.jupiter.api.Test;

/** Checks that the tutorial's crystal bursts into a fan of three shards past the slime. */
class CrystalBurstDemoTest {
    private static final int IMPACT_FRAMES = 4;
    private static final int SHARDS = 3;
    private static final int LATER = 10;

    private final ProjectileDemoTest.RecordingSprite core =
            new ProjectileDemoTest.RecordingSprite(IMPACT_FRAMES);
    private final ProjectileDemoTest.RecordingSprite shards =
            new ProjectileDemoTest.RecordingSprite(IMPACT_FRAMES);
    private final ProjectileDemo crystal = new ProjectileDemo(core);
    private final CrystalBurstDemo demo = new CrystalBurstDemo(crystal, shards);

    @Test
    void noShardsBeforeTheCrystalHits() {
        for (int tick = 0; tick < crystal.hitTick(ProjectileDemoTest.STAGE); tick++) {
            ProjectileDemoTest.draw(demo, tick);
        }

        assertTrue(shards.flights.isEmpty());
        assertFalse(core.flights.isEmpty(), "the crystal flies first");
    }

    @Test
    void threeShardsFanOutForwardAfterTheBurst() {
        int hit = crystal.hitTick(ProjectileDemoTest.STAGE);
        ProjectileDemoTest.draw(demo, hit + LATER);

        assertEquals(SHARDS, shards.flights.size());
        double burstX = crystal.target(ProjectileDemoTest.STAGE).getX();
        ProjectileDisplayData upper = shards.flights.get(0);
        ProjectileDisplayData middle = shards.flights.get(1);
        ProjectileDisplayData lower = shards.flights.get(2);
        assertTrue(middle.getCenterX() > burstX, "the shards fly on past the slime");
        assertEquals(0, middle.getAngleRadians(), 0.001);
        assertTrue(upper.getAngleRadians() < 0 && lower.getAngleRadians() > 0);
        assertTrue(upper.getCenterY() < middle.getCenterY());
        assertTrue(lower.getCenterY() > middle.getCenterY());
        assertEquals(1, core.impacts.size(), "the crystal shatters as they leave");
    }

    @Test
    void shardsAreGoneBeforeTheLoopEnds() {
        ProjectileDemoTest.draw(demo, SpellCard.LOOP_TICKS - 1);

        assertTrue(shards.flights.isEmpty());
    }
}
