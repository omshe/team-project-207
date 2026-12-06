package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the title scene's fonts, text helpers, torches and animation. */
class TitleSceneTest {
    private static final int WIZARD_SCALE = 6;
    private static final int FLICKER_TICKS = 600;
    private static final double DIMMEST = 0.6;
    private static final int LATER = 90;
    private static final int TORCHES = 2;
    private static final int TILE = 64;

    @Test
    void loadsTheBundledPixelFonts() {
        Font title = GameFonts.title(GameFonts.TITLE_GRID);
        Font text = GameFonts.text(GameFonts.TEXT_GRID);
        Font bold = GameFonts.bold(GameFonts.TEXT_GRID * 2);

        assertEquals("Jacquard 24", title.getFamily());
        assertEquals("Silkscreen", text.getFamily());
        assertEquals(GameFonts.TEXT_GRID * 2, bold.getSize2D());
        assertTrue(text.canDisplay('·'), "the saved run's separator");
    }

    @Test
    void wrapsTextBetweenWords() {
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scratch.createGraphics();
        try {
            Font font = GameFonts.text(GameFonts.TEXT_GRID * 2);
            int oneWord = PixelText.width(g2, font, "Replace");
            List<String> lines = PixelText.wrap(g2.getFontMetrics(font),
                    "Replace the saved run", oneWord * 2);

            assertTrue(lines.size() > 1);
            assertEquals("Replace the saved run", String.join(" ", lines));
            assertEquals(List.of(), PixelText.wrap(g2.getFontMetrics(font), "   ", oneWord));
            assertEquals(List.of("Supercalifragilistic"),
                    PixelText.wrap(g2.getFontMetrics(font), "Supercalifragilistic", 1));
        } finally {
            g2.dispose();
        }
    }

    @Test
    void findsOneFlameForEachWallTorchOnEitherSideOfTheTitle() {
        List<Point> flames = new TitleBackdrop().flames();

        assertEquals(TORCHES, flames.size());
        int middle = TitleBackdrop.WIDTH / 2;
        int leftGap = middle - flames.get(0).x;
        int rightGap = flames.get(1).x - middle;
        assertTrue(leftGap > 0 && rightGap > 0, "one torch each side of the middle");
        assertTrue(Math.abs(leftGap - rightGap) < TILE, "about as far out on each side");
    }

    @Test
    void torchesFlickerOutOfStepWithinTheirRange() {
        boolean outOfStep = false;
        for (int tick = 0; tick < FLICKER_TICKS; tick++) {
            double first = TitleLighting.flicker(0, tick);
            double second = TitleLighting.flicker(1, tick);
            assertTrue(first >= DIMMEST && first <= 1, "brightness " + first);
            outOfStep = outOfStep || first != second;
        }
        assertTrue(outOfStep);
    }

    @Test
    void theSceneMovesOverTime() {
        TitleScene scene = new TitleScene(PlayerSprite.wizard(WIZARD_SCALE));

        BufferedImage start = paint(scene, 0);
        BufferedImage later = paint(scene, LATER);

        assertNotEquals(checksum(start), checksum(later));
    }

    private static BufferedImage paint(TitleScene scene, int tick) {
        BufferedImage image = new BufferedImage(TitleScene.WIDTH, TitleScene.HEIGHT,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            scene.draw(g2, MainMenuPanel.TITLE, tick);
        } finally {
            g2.dispose();
        }
        return image;
    }

    private static long checksum(BufferedImage image) {
        long sum = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                sum = sum * 31 + image.getRGB(x, y);
            }
        }
        return sum;
    }
}
