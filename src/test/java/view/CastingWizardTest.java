package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Checks the tutorial wizard's casts: when spells leave the staff, and from where. */
class CastingWizardTest {
    private static final int SIZE = 300;
    private static final int CENTER_X = 150;
    private static final int FEET_Y = 250;

    private final CastingWizard wizard = new CastingWizard();

    @Test
    void everySpellLeavesTheStaffDuringTheCast() {
        for (CastingWizard.Motion motion : CastingWizard.Motion.values()) {
            assertTrue(motion.releaseTick() > 0);
            assertTrue(motion.releaseTick() < CastingWizard.CAST_TICKS);
        }
    }

    @Test
    void theThrustPointsAheadAndTheRaiseReachesHigher() {
        Point2D thrust = wizard.staffTip(CastingWizard.Motion.THRUST, CENTER_X, FEET_Y);
        Point2D raise = wizard.staffTip(CastingWizard.Motion.RAISE, CENTER_X, FEET_Y);

        assertTrue(thrust.getX() > CENTER_X, "the staff points the way the wizard faces");
        assertTrue(thrust.getY() < FEET_Y);
        assertTrue(raise.getY() < thrust.getY());
    }

    @Test
    void castsDuringTheCastAndIdlesAfterIt() {
        int release = CastingWizard.Motion.THRUST.releaseTick();
        int afterCast = CastingWizard.CAST_TICKS + release;

        assertTrue(differs(casting(release), idle(release)), "the cast frame shows");
        assertFalse(differs(casting(afterCast), idle(afterCast)), "back to idle");
    }

    private BufferedImage casting(int tick) {
        BufferedImage image = blank();
        Graphics2D graphics = image.createGraphics();
        wizard.drawCasting(graphics, CastingWizard.Motion.THRUST, tick, CENTER_X, FEET_Y);
        graphics.dispose();
        return image;
    }

    private BufferedImage idle(int tick) {
        BufferedImage image = blank();
        Graphics2D graphics = image.createGraphics();
        wizard.drawIdle(graphics, tick, CENTER_X, FEET_Y);
        graphics.dispose();
        return image;
    }

    private static BufferedImage blank() {
        return new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    }

    private static boolean differs(BufferedImage first, BufferedImage second) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (first.getRGB(x, y) != second.getRGB(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }
}
