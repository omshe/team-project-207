package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.BossBarDisplayData;
import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks the boss bar along the bottom of the screen: centred with its medallion, clear of the
 * feedback toast, charging up when the boss appears, with a fill that drains away from the
 * portrait and burns orange while the boss is enraged, even quarter notches, and a pale stretch
 * of lost health that holds and then drains after a hit while the bar shakes.
 */
class BossHealthBarTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private final BossHealthBar bar = new BossHealthBar(Map.of("werebear", "werebear-face.png"));

    private static BossBarDisplayData boss(int health, boolean enraged) {
        return new BossBarDisplayData("werebear", "Werebear", health, 20, enraged);
    }

    private static BossBarDisplayData boss(int health, int maxHealth) {
        return new BossBarDisplayData("werebear", "Werebear", health, maxHealth, false);
    }

    private static BufferedImage draw(BossHealthBar bar, BossBarDisplayData values) {
        BufferedImage canvas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            bar.draw(graphics, values, WIDTH, HEIGHT);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    /** Draws the bar until its charge-up is over, and returns the last frame. */
    private static BufferedImage settle(BossHealthBar bar, BossBarDisplayData values) {
        BufferedImage canvas = null;
        for (int frame = 0; frame < BossHealthBar.INTRO_FRAMES; frame++) {
            canvas = draw(bar, values);
        }
        return canvas;
    }

    /** A pixel in the fill's middle row, the given distance right of the fill's left end. */
    private static int fillPixel(BufferedImage canvas, int fromLeft) {
        int fillLeft = BossHealthBar.barLeft(WIDTH) + BossHealthBar.FILL_INSET;
        int middleRow = BossHealthBar.barTop(HEIGHT) + BossHealthBar.FILL_INSET
                + BossHealthBar.FILL_HEIGHT / 2;
        return canvas.getRGB(fillLeft + fromLeft, middleRow);
    }

    private static int green(int argb) {
        return (argb >> 8) & 0xFF;
    }

    @Test
    void barIsCentredAlongTheBottomWithTheMedallionOverlappingItsLeftEnd() {
        int left = BossHealthBar.medallionLeft(WIDTH);
        int barRight = BossHealthBar.barLeft(WIDTH) + BossHealthBar.BAR_WIDTH;
        assertEquals(left, WIDTH - barRight, 1);
        assertTrue(BossHealthBar.barLeft(WIDTH) < left + BossHealthBar.MEDALLION_SIZE);
        assertEquals(HEIGHT - BossHealthBar.BOTTOM_MARGIN,
                BossHealthBar.barTop(HEIGHT) + BossHealthBar.BAR_HEIGHT);
    }

    @Test
    void wholeHudStaysBelowTheFeedbackToast() {
        BufferedImage canvas = settle(bar, boss(20, true));
        int toastBottom = HEIGHT - FeedbackToast.BOTTOM_GAP;
        for (int y = 0; y < toastBottom; y++) {
            for (int x = 0; x < WIDTH; x++) {
                assertEquals(0, canvas.getRGB(x, y) >>> 24, "painted at " + x + ", " + y);
            }
        }
    }

    @Test
    void barChargesUpWhenTheBossAppears() {
        BossHealthBar fresh = new BossHealthBar();
        int farEnd = BossHealthBar.FILL_FULL_WIDTH - 4;
        BufferedImage firstFrame = draw(fresh, boss(20, false));
        BufferedImage settled = settle(fresh, boss(20, false));

        assertNotEquals(fillPixel(settled, farEnd), fillPixel(firstFrame, farEnd));
        assertEquals(fillPixel(settled, 6), fillPixel(firstFrame, 6));
        assertEquals(BossHealthBar.fillWidth(20, 20),
                fresh.advance(boss(20, false), BossHealthBar.fillWidth(20, 20)));
    }

    @Test
    void fillIsAnchoredAtThePortraitAndDrainsAwayFromIt() {
        BufferedImage half = settle(new BossHealthBar(), boss(10, false));
        BufferedImage full = settle(new BossHealthBar(), boss(20, false));
        int farEnd = BossHealthBar.FILL_FULL_WIDTH - 5;

        assertNotEquals(fillPixel(half, 5), fillPixel(half, farEnd));
        assertEquals(fillPixel(full, 5), fillPixel(half, 5));
        assertNotEquals(fillPixel(half, farEnd), fillPixel(full, farEnd));
    }

    @Test
    void fillWidthKeepsToTheGridAndShowsAnyHealthLeft() {
        assertEquals(BossHealthBar.FILL_FULL_WIDTH, BossHealthBar.fillWidth(20, 20));
        assertEquals(BossHealthBar.FILL_FULL_WIDTH / 2, BossHealthBar.fillWidth(10, 20));
        assertEquals(2, BossHealthBar.fillWidth(1, 1000));
        assertEquals(0, BossHealthBar.fillWidth(0, 20));
        assertEquals(0, BossHealthBar.fillWidth(7, 25) % 2);
    }

    @Test
    void notchesSplitTheBarIntoEqualQuartersOnThePixelGrid() {
        int fillLeft = BossHealthBar.barLeft(WIDTH) + BossHealthBar.FILL_INSET;
        int previous = fillLeft;
        for (int part = 1; part < BossHealthBar.NOTCH_PARTS; part++) {
            int notch = BossHealthBar.notchX(fillLeft, part);
            assertEquals(BossHealthBar.FILL_FULL_WIDTH / BossHealthBar.NOTCH_PARTS,
                    notch - previous);
            assertEquals(0, (notch - fillLeft) % 2);
            previous = notch;
        }
    }

    @Test
    void fullBarLooksTheSameWhateverTheMaximumHealth() {
        // No segment per point of health, so 20 and 30 health draw the same fill (only the
        // "n / n" text above it differs).
        BufferedImage twenty = settle(new BossHealthBar(), boss(20, 20));
        BufferedImage thirty = settle(new BossHealthBar(), boss(30, 30));

        for (int x = 0; x < BossHealthBar.FILL_FULL_WIDTH; x++) {
            assertEquals(fillPixel(twenty, x), fillPixel(thirty, x), "x " + x);
        }
    }

    @Test
    void lostHealthHoldsAfterHitThenDrainsToTheFill() {
        BossHealthBar fresh = new BossHealthBar();
        int full = BossHealthBar.fillWidth(20, 20);
        int afterHit = BossHealthBar.fillWidth(14, 20);
        fresh.advance(boss(20, false), full);
        assertEquals(full, fresh.trailWidth(), 1e-9);

        fresh.advance(boss(14, false), afterHit);
        assertEquals(full, fresh.trailWidth(), 1e-9);
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES; frame++) {
            fresh.advance(boss(14, false), afterHit);
            assertEquals(full, fresh.trailWidth(), 1e-9);
        }
        fresh.advance(boss(14, false), afterHit);
        assertEquals(full - BossHealthBar.TRAIL_DRAIN_PER_FRAME, fresh.trailWidth(), 1e-9);
        for (int frame = 0; frame < 100; frame++) {
            fresh.advance(boss(14, false), afterHit);
        }
        assertEquals(afterHit, fresh.trailWidth(), 1e-9);
    }

    @Test
    void anotherHitRestartsTheHoldWithoutMovingTheStretch() {
        BossHealthBar fresh = new BossHealthBar();
        int full = BossHealthBar.fillWidth(20, 20);
        fresh.advance(boss(20, false), full);
        fresh.advance(boss(14, false), BossHealthBar.fillWidth(14, 20));
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES - 1; frame++) {
            fresh.advance(boss(14, false), BossHealthBar.fillWidth(14, 20));
        }

        fresh.advance(boss(11, false), BossHealthBar.fillWidth(11, 20));
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES; frame++) {
            fresh.advance(boss(11, false), BossHealthBar.fillWidth(11, 20));
            assertEquals(full, fresh.trailWidth(), 1e-9);
        }
    }

    @Test
    void healingOrNewBossResetsTheStretchToTheFill() {
        BossHealthBar fresh = new BossHealthBar();
        fresh.advance(boss(20, false), BossHealthBar.fillWidth(20, 20));
        fresh.advance(boss(10, false), BossHealthBar.fillWidth(10, 20));

        // The boss returns with more health: a new bar, nothing lost yet.
        int returned = BossHealthBar.fillWidth(25, 25);
        fresh.advance(boss(25, 25), returned);
        assertEquals(returned, fresh.trailWidth(), 1e-9);
        int lower = BossHealthBar.fillWidth(5, 25);
        fresh.advance(boss(5, 25), lower);
        assertEquals(returned, fresh.trailWidth(), 1e-9);
    }

    @Test
    void hitShakesTheBarBriefly() {
        BossHealthBar fresh = new BossHealthBar();
        fresh.advance(boss(20, false), BossHealthBar.fillWidth(20, 20));
        assertEquals(0, fresh.shakeOffset());

        fresh.advance(boss(15, false), BossHealthBar.fillWidth(15, 20));
        assertNotEquals(0, fresh.shakeOffset());
        for (int frame = 0; frame < BossHealthBar.SHAKE_FRAMES; frame++) {
            fresh.advance(boss(15, false), BossHealthBar.fillWidth(15, 20));
        }
        assertEquals(0, fresh.shakeOffset());
    }

    @Test
    void lostHealthIsDrawnPaleBetweenTheFillAndWhereItWas() {
        BossHealthBar fresh = new BossHealthBar();
        settle(fresh, boss(20, false));
        BufferedImage afterHit = draw(fresh, boss(10, false));
        BufferedImage settled = settle(new BossHealthBar(), boss(10, false));
        int inLostPart = BossHealthBar.fillWidth(10, 20) + 10;

        int pale = fillPixel(afterHit, inLostPart);
        assertTrue(green(pale) > 150, "pale, not dark trough");
        assertNotEquals(pale, fillPixel(settled, inLostPart));
    }

    @Test
    void paleColourMovesMostOfTheWayToWhiteAndKeepsAlpha() {
        Color pale = BossHealthBar.toPale(new Color(100, 0, 255, 128));

        assertEquals(Math.round(100 + 155 * 0.6), pale.getRed());
        assertEquals(Math.round(255 * 0.6), pale.getGreen());
        assertEquals(255, pale.getBlue());
        assertEquals(128, pale.getAlpha());
    }

    @Test
    void enragedFillBurnsOrangeAndPortraitIsTinted() {
        BufferedImage calm = settle(new BossHealthBar(Map.of("werebear", "werebear-face.png")),
                boss(20, false));
        BufferedImage enraged = settle(new BossHealthBar(Map.of("werebear",
                "werebear-face.png")), boss(20, true));

        assertTrue(green(fillPixel(enraged, 20)) > green(fillPixel(calm, 20)) + 30);
        int portraitX = BossHealthBar.medallionLeft(WIDTH) + BossHealthBar.MEDALLION_SIZE / 2;
        int portraitY = BossHealthBar.barTop(HEIGHT) + BossHealthBar.BAR_HEIGHT / 2;
        assertNotEquals(calm.getRGB(portraitX, portraitY), enraged.getRGB(portraitX, portraitY));
    }

    @Test
    void enragedBossIsLabelledEnragedAfterItsName() {
        BufferedImage calm = settle(new BossHealthBar(), boss(20, false));
        BufferedImage enraged = settle(new BossHealthBar(), boss(20, true));

        assertFalse(hasLabelOrange(calm));
        assertTrue(hasLabelOrange(enraged));
    }

    /** Whether the strip just above the bar holds the orange "Enraged" lettering. */
    private static boolean hasLabelOrange(BufferedImage canvas) {
        int top = BossHealthBar.barTop(HEIGHT);
        for (int y = top - 24; y < top; y++) {
            for (int x = BossHealthBar.barLeft(WIDTH); x < WIDTH; x++) {
                Color color = new Color(canvas.getRGB(x, y), true);
                if (color.getAlpha() == 255 && color.getRed() > 230
                        && color.getGreen() > 90 && color.getGreen() < 140
                        && color.getBlue() < 100) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void bossWithoutPortraitShowsAnEmptyMedallion() {
        int portraitX = BossHealthBar.medallionLeft(WIDTH) + BossHealthBar.MEDALLION_SIZE / 2;
        int portraitY = BossHealthBar.barTop(HEIGHT) + BossHealthBar.BAR_HEIGHT / 2;

        BufferedImage withPortrait = draw(bar, boss(20, false));
        BufferedImage without = draw(new BossHealthBar(), boss(20, false));

        assertNotEquals(withPortrait.getRGB(portraitX, portraitY),
                without.getRGB(portraitX, portraitY));
    }

    @Test
    void waveLayerDrawsTheBarOnlyWhileBossIsAlive() {
        EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
        EnemyWaveLayer layer = new EnemyWaveLayer(viewModel, Map.of("slime", new SlimeSprite()),
                new EnemyHealthBar(), new ArrowSprite(), bar);

        BufferedImage withoutBoss = paintHud(layer, viewModel.getState());
        EnemyWaveState bossAlive = new EnemyWaveState("Wave 5", "", List.<EnemyDisplayData>of(), 1,
                List.of(), "", 0, boss(20, false));
        BufferedImage withBoss = paintHud(layer, bossAlive);

        assertFalse(Arrays.equals(pixels(withoutBoss), pixels(withBoss)));
        assertEquals(fillPixel(draw(new BossHealthBar(), boss(20, false)), 8),
                fillPixel(withBoss, 8));
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0,
                image.getWidth());
    }

    private static BufferedImage paintHud(EnemyWaveLayer layer, EnemyWaveState state) {
        BufferedImage canvas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            layer.paintHud(graphics, state, WIDTH, HEIGHT);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }
}
