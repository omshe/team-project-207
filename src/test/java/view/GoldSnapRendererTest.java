package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Inspects procedural poses for complete paths, anchored endpoints and actual flicker. */
class GoldSnapRendererTest {
    private final GoldSnapRenderer renderer = new GoldSnapRenderer();
    private final SpellPathDisplayData path = new SpellPathDisplayData("chain_lightning", List.of(
            new SpellPathDisplayData.Point(40, 60), new SpellPathDisplayData.Point(120, 80),
            new SpellPathDisplayData.Point(220, 50), new SpellPathDisplayData.Point(300, 100),
            new SpellPathDisplayData.Point(390, 70)));

    @Test
    void entireChainAppearsAtOnceAndUnconnectedTargetStaysClear() {
        for (int frame = 0; frame < renderer.getFrameCount(); frame++) {
            BufferedImage image = render(frame);
            for (SpellPathDisplayData.Point point : path.getPoints()) {
                assertTrue((image.getRGB((int) point.getX(), (int) point.getY()) >>> 24) > 0);
            }
            assertEquals(0, image.getRGB(460, 150));
            for (int x = 0; x < image.getWidth(); x++) {
                assertEquals(0, image.getRGB(x, 0));
                assertEquals(0, image.getRGB(x, image.getHeight() - 1));
            }
        }
    }

    @Test
    void posesFlickerDeterministicallyAndFade() {
        BufferedImage first = render(0);
        BufferedImage last = render(7);
        assertNotEquals(Arrays.hashCode(pixels(first)), Arrays.hashCode(pixels(render(1))));
        assertEquals(Arrays.hashCode(pixels(first)), Arrays.hashCode(pixels(render(0))));
        assertTrue((first.getRGB(120, 80) >>> 24) > (last.getRGB(120, 80) >>> 24));
        assertEquals(8, renderer.getFrameCount());
    }

    @Test
    void preservesGraphicsStateAndHandlesCoincidentPoints() {
        BufferedImage image = new BufferedImage(500, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.MAGENTA);
        graphics.translate(3, 5);
        renderer.draw(graphics, path, 0);
        assertEquals(Color.MAGENTA, graphics.getColor());
        assertEquals(3, graphics.getTransform().getTranslateX());
        renderer.draw(graphics, new SpellPathDisplayData("chain_lightning", List.of(
                new SpellPathDisplayData.Point(80, 80),
                new SpellPathDisplayData.Point(80, 80))), 0);
        assertThrows(IllegalArgumentException.class, () -> renderer.draw(graphics, path, -1));
        graphics.dispose();
    }

    private BufferedImage render(int frame) {
        BufferedImage image = new BufferedImage(500, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        renderer.draw(graphics, path, frame);
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
