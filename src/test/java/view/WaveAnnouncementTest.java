package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.enemy_wave.WaveBannerDisplayData;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks what the screen shows as a wave starts: the wave's heading for an ordinary wave,
 * fading in and out, or for a boss wave the WARNING banner with its hazard stripes, which opens,
 * flashes, holds and closes.
 */
class WaveAnnouncementTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final Color HEADING = new Color(255, 236, 200);

    private static BufferedImage paint(WaveBannerDisplayData banner) {
        EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
        EnemyWaveLayer layer = new EnemyWaveLayer(viewModel, Map.of("slime", new SlimeSprite()),
                new EnemyHealthBar(), new ArrowSprite());
        EnemyWaveState state = new EnemyWaveState("", "", List.of(), 0, List.of(), "", 0, null,
                banner);
        BufferedImage canvas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            layer.paintHud(graphics, state, WIDTH, HEIGHT);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    private static WaveBannerDisplayData bossWave(long ticks) {
        return new WaveBannerDisplayData("Wave 5", "The Werebear approaches", ticks);
    }

    private static int count(BufferedImage canvas, Color color) {
        int found = 0;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                if (canvas.getRGB(x, y) == color.getRGB()) {
                    found++;
                }
            }
        }
        return found;
    }

    @Test
    void headingFadesInHoldsAndFadesOut() {
        assertTrue(WaveBanner.opacity(0) > 0);
        assertTrue(WaveBanner.opacity(0) < 1);
        assertEquals(1, WaveBanner.opacity(WaveBanner.DURATION_TICKS / 2), 1e-9);
        double late = WaveBanner.opacity(WaveBanner.DURATION_TICKS - 5);
        assertTrue(late > 0 && late < 1);
        assertEquals(0, WaveBanner.opacity(WaveBanner.DURATION_TICKS), 1e-9);
        assertEquals(0, WaveBanner.opacity(-1), 1e-9);
    }

    @Test
    void ordinaryWaveShowsItsHeadingThenLetsItGo() {
        BufferedImage showing = paint(new WaveBannerDisplayData("Wave 3", "", 40));
        BufferedImage over = paint(new WaveBannerDisplayData("Wave 3", "",
                WaveBanner.DURATION_TICKS));

        assertTrue(count(showing, HEADING) > 0);
        assertEquals(0, count(showing, BossWarningBanner.HAZARD_YELLOW));
        assertEquals(0, count(over, HEADING));
    }

    @Test
    void nothingIsAnnouncedBeforeTheFirstWave() {
        BufferedImage canvas = paint(WaveBannerDisplayData.none());

        assertEquals(0, count(canvas, HEADING));
        assertEquals(0, count(canvas, BossWarningBanner.HAZARD_YELLOW));
    }

    @Test
    void warningOpensFromItsCentreHoldsAndCloses() {
        assertTrue(BossWarningBanner.openness(0) > 0);
        assertTrue(BossWarningBanner.openness(0) < 1);
        assertEquals(1, BossWarningBanner.openness(BossWarningBanner.DURATION_TICKS / 2), 1e-9);
        assertTrue(BossWarningBanner.openness(BossWarningBanner.DURATION_TICKS - 3) < 1);
        assertEquals(0, BossWarningBanner.openness(BossWarningBanner.DURATION_TICKS), 1e-9);
        assertFalse(BossWarningBanner.isShowing(BossWarningBanner.DURATION_TICKS));
    }

    @Test
    void bossWaveShowsHazardStripesInsteadOfTheHeading() {
        BufferedImage canvas = paint(bossWave(30));

        assertTrue(count(canvas, BossWarningBanner.HAZARD_YELLOW) > 1000);
        int stripeTop = BossWarningBanner.centreY(HEIGHT) - 46
                - BossWarningBanner.STRIPE_HEIGHT;
        boolean stripes = false;
        for (int x = 0; x < WIDTH; x++) {
            int pixel = canvas.getRGB(x, stripeTop + BossWarningBanner.STRIPE_HEIGHT / 2);
            stripes = stripes || pixel == BossWarningBanner.HAZARD_YELLOW.getRGB();
        }
        assertTrue(stripes, "the top strip runs across the screen");
    }

    @Test
    void warningFlashesWhileYoungThenStaysLit() {
        assertTrue(count(paint(bossWave(30)), BossWarningBanner.TITLE) > 0, "lit");
        assertEquals(0, count(paint(bossWave(40)), BossWarningBanner.TITLE), "dark");
        assertTrue(count(paint(bossWave(130)), BossWarningBanner.TITLE) > 0, "steady");
        assertTrue(count(paint(bossWave(145)), BossWarningBanner.TITLE) > 0, "steady");
    }

    @Test
    void warningIsGoneOnceItCloses() {
        BufferedImage canvas = paint(bossWave(BossWarningBanner.DURATION_TICKS));

        assertEquals(0, count(canvas, BossWarningBanner.HAZARD_YELLOW));
        assertEquals(0, count(canvas, BossWarningBanner.TITLE));
    }

    @Test
    void toastRisesInHoldsAndFadesOut() {
        assertEquals(0, FeedbackToast.opacity(0), 1e-9);
        assertEquals(1, FeedbackToast.opacity(0.5), 1e-9);
        assertTrue(FeedbackToast.opacity(0.9) > 0 && FeedbackToast.opacity(0.9) < 1);
        assertEquals(0, FeedbackToast.opacity(1), 1e-9);
    }
}
