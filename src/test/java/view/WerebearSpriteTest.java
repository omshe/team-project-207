package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks per-move attack sheets and the enraged tint, with the werebear. */
class WerebearSpriteTest {
    private static final String BEAR = "/sprites/enemy/werebear/werebear-";
    private static final int TICKS_PER_FRAME = 6;
    private final EnemySprite bear = new EnemySprite(BEAR + "idle.png", BEAR + "walk.png", null,
            Map.of("swipe", BEAR + "swipe.png", "slam", BEAR + "slam.png"),
            BEAR + "hurt.png", BEAR + "death.png", TICKS_PER_FRAME);

    private static int[] render(EnemySprite sprite, EnemyDisplayData enemy) {
        BufferedImage canvas = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            sprite.draw(graphics, enemy, 0);
        } finally {
            graphics.dispose();
        }
        return canvas.getRGB(0, 0, 200, 200, null, 0, 200);
    }

    private static EnemyDisplayData bear(boolean attacking, int ticksIntoAttack,
                                         EnemyDisplayData.Status status) {
        return new EnemyDisplayData(60, 80, 63, 57, false, false, false, 0, 20, 25, "werebear",
                attacking, ticksIntoAttack, status);
    }

    private static EnemyDisplayData calm() {
        return bear(false, 0, EnemyDisplayData.Status.calm());
    }

    @Test
    void eachMoveIsDrawnFromItsOwnSheet() {
        // Frame 5 of each sheet is the blow: a claw slash or bursting spikes.
        int[] swipe = render(bear, bear(true, 30, new EnemyDisplayData.Status("swipe", false,
                0, false)));
        int[] slam = render(bear, bear(true, 30, new EnemyDisplayData.Status("slam", false, 0,
                false)));

        assertFalse(Arrays.equals(swipe, slam));
        assertFalse(Arrays.equals(render(bear, calm()), slam));
    }

    @Test
    void moveWithoutSheetFallsBackToWalkingOrIdling() {
        int[] dance = render(bear, bear(true, 30, new EnemyDisplayData.Status("dance", false, 0,
                false)));

        assertArrayEquals(render(bear, calm()), dance);
        assertEquals(0, bear.getAttackAnimationTicks());
        assertEquals(0, bear.getAttackAnimationTicks("dance"));
        assertEquals(54, bear.getAttackAnimationTicks("swipe"));
    }

    @Test
    void enragedMobIsTintedRed() {
        int[] enraged = render(bear, bear(false, 0, new EnemyDisplayData.Status("", false, 0,
                true)));

        assertFalse(Arrays.equals(render(bear, calm()), enraged));
        // Drawing it again reuses the tinted frame and gives the same picture.
        assertArrayEquals(enraged, render(bear, bear(false, 0,
                new EnemyDisplayData.Status("", false, 0, true))));
    }

    @Test
    void tintMixesVisiblePixelsTowardRedAndKeepsClearOnesClear() {
        BufferedImage image = new BufferedImage(2, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFF0000FF);
        image.setRGB(1, 0, 0x00000000);

        BufferedImage tinted = EnemySprite.tintRed(image);

        int pixel = tinted.getRGB(0, 0);
        assertEquals(0xFF, pixel >>> 24);
        assertNotEquals(0, (pixel >> 16) & 0xFF);
        assertEquals(0, tinted.getRGB(1, 0) >>> 24);
    }
}
