package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Checks the blocking card's loop: the arrow lands, the shield flashes, breaks and returns. */
class ShieldDemoTest {
    /** The arena's archer releases its arrow on tick 36 of its attack. */
    private static final int ARROW_RELEASE = 36;
    private static final int CARD_TOP = 0;

    private final ShieldDemo demo = new ShieldDemo(new CastingWizard());

    @Test
    void theArrowLandsAfterItIsLoosedAndTheShieldIsBackBeforeTheLoopEnds() {
        assertTrue(demo.hitTick() > ARROW_RELEASE);
        assertTrue(demo.hitTick() + ShieldDemo.BROKEN_TICKS < ShieldDemo.LOOP_TICKS);
    }

    @Test
    void theShieldIsUpUntilTheBlockBreaksIt() {
        int hit = demo.hitTick();

        assertTrue(demo.isShieldRaised(0));
        assertTrue(demo.isShieldRaised(hit - 1));
        assertFalse(demo.isShieldRaised(hit));
        assertFalse(demo.isShieldRaised(hit + ShieldDemo.BROKEN_TICKS - 1));
        assertTrue(demo.isShieldRaised(hit + ShieldDemo.BROKEN_TICKS), "it comes back");
    }

    @Test
    void theBlockFlashesWhiteAndFades() {
        int hit = demo.hitTick();

        assertEquals(0, demo.flashStrength(hit - 1));
        assertEquals(1, demo.flashStrength(hit));
        assertTrue(demo.flashStrength(hit + 1) < 1);
        assertTrue(demo.flashStrength(hit + 1) > 0);
        assertEquals(0, demo.flashStrength(hit + ShieldDemo.FLASH_TICKS));
    }

    @Test
    void drawsEveryMomentOfTheLoop() {
        BufferedImage image = new BufferedImage(ShieldDemo.WIDTH, ShieldDemo.HEIGHT,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            for (int tick = 0; tick < ShieldDemo.LOOP_TICKS * 2; tick++) {
                demo.draw(graphics, 0, CARD_TOP, tick);
            }
        } finally {
            graphics.dispose();
        }
    }
}
