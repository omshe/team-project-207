package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that the tutorial's lightning chains from the staff through both slimes once. */
class ChainLightningDemoTest {
    private static final int POSES = 8;
    private static final int PATH_POINTS = 3;

    private final List<SpellPathDisplayData> paths = new ArrayList<>();
    private final List<Integer> poses = new ArrayList<>();
    private final ChainLightningDemo demo = new ChainLightningDemo(new SpellPathRenderer() {
        @Override
        public int getFrameCount() {
            return POSES;
        }

        @Override
        public void draw(Graphics2D graphics, SpellPathDisplayData path, int frame) {
            paths.add(path);
            poses.add(frame);
        }
    });

    @Test
    void strikesWhenTheStaffThrusts() {
        int release = demo.motion().releaseTick();
        ProjectileDemoTest.draw(demo, release - 1);
        assertTrue(paths.isEmpty());

        ProjectileDemoTest.draw(demo, release);
        assertEquals(List.of(0), poses);
    }

    @Test
    void chainsFromTheStaffTipToTheNearSlimeThenTheFarOne() {
        ProjectileDemoTest.draw(demo, demo.motion().releaseTick());

        List<SpellPathDisplayData.Point> points = paths.get(0).getPoints();
        assertEquals(PATH_POINTS, points.size());
        assertEquals(ProjectileDemoTest.STAGE.staffTip().getX(), points.get(0).getX(), 0.001);
        assertEquals(ProjectileDemoTest.STAGE.staffTip().getY(), points.get(0).getY(), 0.001);
        assertTrue(points.get(1).getX() > points.get(0).getX());
        assertTrue(points.get(2).getX() > points.get(1).getX());
    }

    @Test
    void playsEveryPoseOnceThenFades() {
        for (int tick = 0; tick < SpellCard.LOOP_TICKS; tick++) {
            ProjectileDemoTest.draw(demo, tick);
        }

        for (int pose = 0; pose < POSES; pose++) {
            assertTrue(poses.contains(pose), "pose " + pose + " is shown");
        }
        assertTrue(poses.stream().allMatch(pose -> pose < POSES));
    }
}
