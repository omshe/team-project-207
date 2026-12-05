package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Checks that a hurt mob plays its hurt animation once, unless it is mid-attack. */
class EnemyFlinchTest {
    private static final String ORC = "/sprites/enemy/orc/armored-orc-";
    private static final int TICKS_PER_FRAME = 6;
    private final EnemySprite orc = new EnemySprite(ORC + "idle.png", ORC + "walk.png",
            ORC + "attack.png", ORC + "hurt.png", ORC + "death.png", TICKS_PER_FRAME);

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

    private static EnemyDisplayData orc(boolean attacking, boolean hurt, int ticksSinceHurt) {
        return new EnemyDisplayData(60, 80, 50, 42, false, false, false, 0, 3, 5,
                "armored_orc", attacking, 12,
                new EnemyDisplayData.Status("", hurt, ticksSinceHurt, false));
    }

    @Test
    void hurtMobFlinchesOnceThenGoesBackToIdling() {
        assertEquals(24, orc.getHurtAnimationTicks());
        int[] idle = render(orc, orc(false, false, 0));

        assertFalse(Arrays.equals(idle, render(orc, orc(false, true, 6))));
        assertArrayEquals(idle, render(orc, orc(false, true, 24)));
    }

    @Test
    void attackIsShownInsteadOfFlinch() {
        assertArrayEquals(render(orc, orc(true, false, 0)), render(orc, orc(true, true, 0)));
    }

    @Test
    void mobWithoutHurtSheetNeverFlinches() {
        EnemySprite noHurt = new EnemySprite(ORC + "idle.png", ORC + "walk.png",
                ORC + "attack.png", ORC + "death.png", TICKS_PER_FRAME);

        assertEquals(0, noHurt.getHurtAnimationTicks());
        assertArrayEquals(render(noHurt, orc(false, false, 0)),
                render(noHurt, orc(false, true, 0)));
    }
}
