package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Checks that the tutorial's meteor shower is called down from above and then clears. */
class MeteorShowerDemoTest {
    private static final int STAGE_WIDTH = 236;
    private static final int STAGE_HEIGHT = 116;
    /** Ticks after the staff flares when the shower is well under way. */
    private static final int MID_SHOWER = 50;
    /** The slimes' idle loop: six frames of eight ticks. */
    private static final int IDLE_LOOP = 48;
    /** A tick after the shower, with the slimes on the same idle frame as at tick 0. */
    private static final int AFTER_SHOWER = IDLE_LOOP * 3;

    private final MeteorShowerDemo demo = new MeteorShowerDemo(new MeteorShowerSprite());

    @Test
    void theWizardRaisesTheStaff() {
        assertEquals(CastingWizard.Motion.RAISE, demo.motion());
    }

    @Test
    void theShowerAppearsOnlyAfterTheStaffFlaresAndIsGoneBeforeTheLoopEnds() {
        int release = demo.motion().releaseTick();
        BufferedImage slimesOnly = draw(0);

        assertTrue(differs(slimesOnly, draw(release + MID_SHOWER)), "meteors and their circle");
        assertFalse(differs(slimesOnly, draw(AFTER_SHOWER)),
                "the shower has ended and the slimes idle as at the start");
    }

    @Test
    void drawsEveryMomentOfTheLoop() {
        for (int tick = 0; tick < SpellCard.LOOP_TICKS; tick++) {
            draw(tick);
        }
    }

    private BufferedImage draw(int tick) {
        BufferedImage image = new BufferedImage(STAGE_WIDTH, STAGE_HEIGHT,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            demo.draw(graphics, ProjectileDemoTest.STAGE, tick);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static boolean differs(BufferedImage first, BufferedImage second) {
        for (int y = 0; y < first.getHeight(); y++) {
            for (int x = 0; x < first.getWidth(); x++) {
                if (first.getRGB(x, y) != second.getRGB(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }
}
