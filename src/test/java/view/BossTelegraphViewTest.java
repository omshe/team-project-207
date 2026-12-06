package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/**
 * Checks what the view shows so the player can read the boss: the danger zone of a blow being
 * wound up, the shockwave drawn as bursting spikes, and the werebear raised over its shadow
 * mid-leap.
 */
class BossTelegraphViewTest {
    private static final int SIZE = 300;
    private static final String BEAR = "/sprites/enemy/werebear/werebear-";
    private final EnemySprite bear = new EnemySprite(BEAR + "idle.png", BEAR + "walk.png",
            BEAR + "death.png", 6);
    private final ShockwaveSprite shockwave = new ShockwaveSprite();

    private static BufferedImage render(Consumer<Graphics2D> painter) {
        BufferedImage canvas = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            painter.accept(graphics);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    private static EnemyDisplayData bear(int lift, EnemyDisplayData.Area zone) {
        return new EnemyDisplayData(120, 150, 63, 57, false, false, false, 0, 20, 20, "werebear",
                false, 0, new EnemyDisplayData.Status("", false, 0, false, lift, zone));
    }

    /** The highest row with any visible pixel, or -1 if the image is empty. */
    private static int topVisibleRow(BufferedImage image) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    return y;
                }
            }
        }
        return -1;
    }

    @Test
    void jumpingBossIsDrawnItsLiftHigherOverShadow() {
        BufferedImage grounded = render(graphics -> bear.draw(graphics, bear(0, null), 0));
        BufferedImage jumping = render(graphics -> bear.draw(graphics, bear(30, null), 0));

        assertEquals(topVisibleRow(grounded) - 30, topVisibleRow(jumping));
        // The shadow sits on the ground under its feet (hitbox bottom 207), where the grounded
        // bear's own feet are drawn instead.
        assertTrue((jumping.getRGB(151, 204) >>> 24) != 0);
    }

    @Test
    void shockwaveCyclesThroughItsBurstsAndLeansTheWayItGoes() {
        assertEquals(0, shockwave.frameAt(0));
        assertEquals(1, shockwave.frameAt(ShockwaveSprite.TICKS_PER_FRAME));
        assertEquals(2, shockwave.frameAt(2 * ShockwaveSprite.TICKS_PER_FRAME));
        assertEquals(0, shockwave.frameAt(3 * ShockwaveSprite.TICKS_PER_FRAME));

        int tick = ShockwaveSprite.TICKS_PER_FRAME;
        BufferedImage right = render(graphics -> shockwave.draw(graphics,
                new EnemyProjectileDisplayData("shockwave", 150, 150, 0, tick)));
        BufferedImage left = render(graphics -> shockwave.draw(graphics,
                new EnemyProjectileDisplayData("shockwave", 150, 150, Math.PI, tick)));

        assertFalse(Arrays.equals(pixels(right), pixels(left)));
        assertTrue(topVisibleRow(right) >= 0);
    }

    @Test
    void layerShadesDangerZonesAndDrawsEachMissileWithItsOwnSprite() {
        EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
        EnemyWaveLayer layer = new EnemyWaveLayer(viewModel, Map.of("werebear", bear),
                new EnemyHealthBar(), Map.of("arrow", new ArrowSprite(), "shockwave", shockwave),
                new BossHealthBar(SIZE));
        EnemyProjectileDisplayData wave =
                new EnemyProjectileDisplayData("shockwave", 60, 60, 0, 0);
        viewModel.setState(new EnemyWaveState("Wave 5", "",
                List.of(bear(0, new EnemyDisplayData.Area(10, 250, 40, 20))), 0, List.of(wave),
                "", 0));

        BufferedImage painted = render(graphics -> layer.paintWorld(graphics));
        final BufferedImage spikesAlone = render(graphics -> shockwave.draw(graphics, wave));

        // Inside the zone the canvas is a see-through red (blending may round a channel by 1).
        int zonePixel = painted.getRGB(30, 260);
        assertEquals(EnemyWaveLayer.DANGER_FILL.getRed(), (zonePixel >> 16) & 0xFF, 1);
        assertEquals(EnemyWaveLayer.DANGER_FILL.getGreen(), (zonePixel >> 8) & 0xFF, 1);
        assertTrue((zonePixel >>> 24) > 0);
        assertArrayEquals(spikesAlone.getRGB(30, 30, 60, 60, null, 0, 60),
                painted.getRGB(30, 30, 60, 60, null, 0, 60));
    }

    @Test
    void missileOfAnUnlistedKindIsDrawnAsAnArrow() {
        EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
        ArrowSprite arrow = new ArrowSprite();
        EnemyWaveLayer layer = new EnemyWaveLayer(viewModel, Map.of("werebear", bear),
                new EnemyHealthBar(), arrow);
        EnemyProjectileDisplayData boulder =
                new EnemyProjectileDisplayData("boulder", 60, 60, 0, 0);
        viewModel.setState(new EnemyWaveState("", "", List.of(), 0, List.of(boulder), "", 0));

        BufferedImage painted = render(graphics -> layer.paintWorld(graphics));
        BufferedImage arrowAlone = render(graphics -> arrow.draw(graphics, boulder));

        assertArrayEquals(pixels(arrowAlone), pixels(painted));
    }
}
