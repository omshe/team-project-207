package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks the "+3 HP" popup beside the health bar: shown after a heal, gone 1.5 s later. */
class HealPopupTest {

    private static BufferedImage paint(String healText, long ticksSinceHeal) {
        EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
        viewModel.setState(new EnemyWaveState("Wave 2", "", List.of(), 5, List.of(), healText,
                ticksSinceHeal));
        EnemyWaveLayer layer = new EnemyWaveLayer(viewModel, Map.of("slime", new SlimeSprite()),
                new EnemyHealthBar(), new ArrowSprite());
        BufferedImage canvas = new BufferedImage(480, 160, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            layer.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    private static boolean hasGreenText(BufferedImage canvas) {
        for (int y = 30; y < 80; y++) {
            for (int x = EnemyWaveLayer.HEAL_POPUP_LEFT; x < 460; x++) {
                Color color = new Color(canvas.getRGB(x, y), true);
                if (color.getAlpha() > 100 && color.getGreen() > 150
                        && color.getGreen() > color.getRed() + 60) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void freshHealShowsGreenTextBesideTheHealthBar() {
        assertTrue(hasGreenText(paint("+3 HP", 0)));
    }

    @Test
    void popupIsGoneOnceItHasFaded() {
        assertFalse(hasGreenText(paint("+3 HP", EnemyWaveLayer.HEAL_POPUP_TICKS)));
    }

    @Test
    void nothingShowsBeforeTheFirstHeal() {
        assertFalse(hasGreenText(paint("", 0)));
    }
}
