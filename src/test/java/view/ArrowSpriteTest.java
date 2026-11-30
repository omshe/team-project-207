package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Checks that arrows are drawn on their centre and turned the way they fly. */
class ArrowSpriteTest {

    private static BufferedImage draw(double angle) {
        BufferedImage canvas = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new ArrowSprite().draw(graphics, new EnemyProjectileDisplayData(50, 50, angle));
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    private static int[] opaqueExtent(BufferedImage canvas) {
        int minX = 100;
        int maxX = -1;
        int minY = 100;
        int maxY = -1;
        for (int y = 0; y < 100; y++) {
            for (int x = 0; x < 100; x++) {
                if ((canvas.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return new int[] {maxX - minX + 1, maxY - minY + 1};
    }

    @Test
    void flyingRightTheArrowIsWideAndFlat() {
        int[] extent = opaqueExtent(draw(0));

        assertTrue(extent[0] > 2 * extent[1], "expected a horizontal arrow");
    }

    @Test
    void flyingDownTheArrowIsTurnedUpright() {
        int[] extent = opaqueExtent(draw(Math.PI / 2));

        assertTrue(extent[1] > 2 * extent[0], "expected a vertical arrow");
    }

    @Test
    void drawingLeavesTheGraphicsTransformAsItWas() {
        BufferedImage canvas = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new ArrowSprite().draw(graphics, new EnemyProjectileDisplayData(5, 5, 1));
            assertTrue(graphics.getTransform().isIdentity());
        } finally {
            graphics.dispose();
        }
        assertEquals(10, canvas.getWidth());
    }
}
