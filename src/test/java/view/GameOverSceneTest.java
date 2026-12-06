package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks the death scene's opening, its heartbeat and its pixel icons. */
class GameOverSceneTest {
    private static final int WIZARD_SCALE = 6;
    private static final int LONG_AFTER = 3000;
    private static final int LATER = 90;
    private static final double EPSILON = 1e-9;
    private static final int SECOND = 60;
    private static final int WIZARD_CANVAS = 640;
    /** The title's main blood red, which only its letters use. */
    private static final int TITLE_RED = new Color(204, 36, 48).getRGB();

    private final GameOverScene scene = new GameOverScene(PlayerSprite.wizard(WIZARD_SCALE));

    @Test
    void theHeartBeatsThenFadesAndStops() {
        assertEquals(DeathLighting.HEART_REST, DeathLighting.heartbeat(0), EPSILON);
        double firstSecond = brightest(0, SECOND);
        double secondSecond = brightest(SECOND, 2 * SECOND);
        double later = brightest(3 * SECOND, 5 * SECOND);

        assertTrue(firstSecond > DeathLighting.HEART_REST + 0.3, "the first beat is bright");
        assertTrue(secondSecond < firstSecond, "each beat is weaker");
        assertTrue(later < secondSecond);
        for (int tick = 0; tick < LONG_AFTER; tick++) {
            double now = DeathLighting.heartbeat(tick);
            assertTrue(now >= DeathLighting.HEART_REST && now <= 1, "brightness " + now);
        }
        assertEquals(DeathLighting.HEART_REST, DeathLighting.heartbeat(LONG_AFTER), 1e-3,
                "the heart has stopped");
    }

    @Test
    void theWizardStandsThenFallsAndLiesStill() {
        FallenWizard wizard = new FallenWizard(WIZARD_SCALE);
        long standing = checksum(wizardAt(wizard, -LATER));
        long falling = checksum(wizardAt(wizard, 0));
        long fallen = checksum(wizardAt(wizard, wizard.fallTicks()));

        assertEquals(standing, falling, "he stands on the first frame until he falls");
        assertNotEquals(falling, fallen);
        assertEquals(fallen, checksum(wizardAt(wizard, wizard.fallTicks() + LONG_AFTER)),
                "he lies on the last frame");
    }

    @Test
    void theTitleDropsInOnlyAfterTheOpeningBegins() {
        assertFalse(contains(paint(0), TITLE_RED), "no title before the opening");
        assertTrue(contains(paint(GameOverScene.openingTicks()), TITLE_RED));
    }

    @Test
    void theSceneMovesOverTime() {
        assertNotEquals(checksum(paint(GameOverScene.openingTicks())),
                checksum(paint(GameOverScene.openingTicks() + LATER)));
    }

    @Test
    void iconsAreDrawnPixelForPixelFromTheirRows() {
        PixelIcon icon = new PixelIcon(new String[] {"r.", ".r"}, Map.of('r', Color.RED));

        assertEquals(2, icon.width());
        assertEquals(2, icon.height());
        assertEquals(Color.RED.getRGB(), icon.argbAt(0, 0));
        assertEquals(0, icon.argbAt(1, 0), "a dot stays clear");
        for (PixelIcon result : new PixelIcon[] {ResultIcons.SKULL, ResultIcons.HOURGLASS,
            ResultIcons.BANNER, ResultIcons.CROWN}) {
            assertEquals(11, result.width(), "every result icon fits its column");
        }
    }

    @Test
    void iconsRejectUnevenRowsAndUnknownColours() {
        assertThrows(IllegalArgumentException.class,
                () -> new PixelIcon(new String[] {"rr", "r"}, Map.of('r', Color.RED)));
        assertThrows(IllegalArgumentException.class,
                () -> new PixelIcon(new String[] {"rx"}, Map.of('r', Color.RED)));
        assertThrows(IllegalArgumentException.class,
                () -> new PixelIcon(new String[] {}, Map.of('r', Color.RED)));
    }

    private BufferedImage paint(int tick) {
        BufferedImage image = new BufferedImage(GameOverScene.WIDTH, GameOverScene.HEIGHT,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            scene.draw(g2, tick);
        } finally {
            g2.dispose();
        }
        return image;
    }

    private static double brightest(int from, int to) {
        double brightest = 0;
        for (int tick = from; tick < to; tick++) {
            brightest = Math.max(brightest, DeathLighting.heartbeat(tick));
        }
        return brightest;
    }

    private static BufferedImage wizardAt(FallenWizard wizard, int tick) {
        BufferedImage image = new BufferedImage(WIZARD_CANVAS, WIZARD_CANVAS,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            wizard.draw(g2, WIZARD_CANVAS / 2, WIZARD_CANVAS - 1, tick);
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

    private static boolean contains(BufferedImage image, int rgb) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }
}
