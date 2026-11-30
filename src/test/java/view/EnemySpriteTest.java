package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Checks the general mob sprite with the armored orc's sheets. */
class EnemySpriteTest {
    private static final String ORC = "/sprites/enemy/orc/armored-orc-";
    private final EnemySprite orc = new EnemySprite(ORC + "idle.png", ORC + "walk.png",
            ORC + "attack.png", ORC + "death.png", 6);

    private static int[] render(EnemySprite sprite, EnemyDisplayData enemy) {
        BufferedImage canvas = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            sprite.draw(graphics, enemy, 0);
        } finally {
            graphics.dispose();
        }
        return canvas.getRGB(0, 0, 300, 300, null, 0, 300);
    }

    private static EnemyDisplayData orcAt(boolean attacking, int ticksIntoAttack) {
        return new EnemyDisplayData(100, 100, 50, 42, false, false, false, 0, 5, 5, "orc",
                attacking, ticksIntoAttack);
    }

    @Test
    void animationLengthsComeFromTheSheets() {
        // The armored orc's attack has 7 frames and its death 4, at 6 ticks each.
        assertEquals(42, orc.getAttackAnimationTicks());
        assertEquals(24, orc.getDeathAnimationTicks());
        assertEquals(0, new SlimeSprite().getAttackAnimationTicks());
    }

    @Test
    void swingingOrcIsDrawnFromItsAttackSheet() {
        int[] standing = render(orc, orcAt(false, 0));
        int[] swinging = render(orc, orcAt(true, 30));

        assertFalse(Arrays.equals(standing, swinging));
    }

    @Test
    void attackFramesFollowTheTicksIntoTheAttack() {
        assertFalse(Arrays.equals(render(orc, orcAt(true, 0)), render(orc, orcAt(true, 30))));
    }
}
