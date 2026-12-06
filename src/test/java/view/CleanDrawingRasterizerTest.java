package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingImageHandoffAdapter;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.CapturedDrawing.CleanImage;
import use_case.prepare_spell.SourceRasterFixture;

/** Checks the drawing behavior at this layer. */
class CleanDrawingRasterizerTest {
    private static final int WIDTH = 96;
    private static final int HEIGHT = 72;

    @Test
    void cleanRasterMatchesTheThreeSourceSpaceFixtures() throws IOException {
        for (String name : List.of("circle", "multistroke", "pen-up")) {
            final CleanImage image = render(name);
            final String resource = "/drawing/clean-capture-v1-" + name + ".png";
            final BufferedImage expected = ImageIO.read(getClass().getResource(resource));
            final byte[] pixels = image.grayscale();
            assertEquals(expected.getWidth(), image.width());
            assertEquals(expected.getHeight(), image.height());
            for (int row = 0; row < image.height(); row++) {
                for (int column = 0; column < image.width(); column++) {
                    final int sample = Byte.toUnsignedInt(pixels[row * image.width() + column]);
                    assertEquals(expected.getRaster().getSample(column, row, 0), sample);
                }
            }
        }
    }

    @Test
    void keepsHolesAndPenUpGapsBlackAndUsesGrayscaleEdges() {
        final CleanImage circle = render("circle");
        assertEquals(0, sample(circle, 48, 36));
        assertEquals(255, sample(circle, 68, 36));
        assertEquals(0, sample(circle, 1, 1));

        final CleanImage penUp = render("pen-up");
        assertEquals(255, sample(penUp, 20, 24));
        assertEquals(0, sample(penUp, 48, 24));
        assertEquals(255, sample(penUp, 72, 48));
        final int edge = sample(penUp, 20, 25);
        assertTrue(edge > 0 && edge < 255);
    }

    static CleanImage render(String name) {
        return new DrawingImageHandoffAdapter(new CleanDrawingRasterizer())
                .prepare(SourceRasterFixture.drawing(WIDTH, HEIGHT, paths(name))).cleanImage();
    }

    private static int sample(CleanImage image, int column, int row) {
        return Byte.toUnsignedInt(image.grayscale()[row * image.width() + column]);
    }

    private static List<double[][]> paths(String name) {
        if ("circle".equals(name)) {
            final int steps = 40;
            final double[][] loop = new double[steps + 1][2];
            for (int index = 0; index <= steps; index++) {
                final double angle = index * 2 * Math.PI / steps;
                loop[index][0] = 48 + 20 * Math.cos(angle);
                loop[index][1] = 36 + 20 * Math.sin(angle);
            }
            return List.<double[][]>of(loop);
        }
        if ("multistroke".equals(name)) {
            return List.of(new double[][] {{27, 23}, {64, 52}},
                    new double[][] {{68, 21}, {26, 49}}, new double[][] {{80, 54}});
        }
        return List.of(new double[][] {{12, 24}, {30, 24}},
                new double[][] {{65, 48}, {82, 48}});
    }
}
