package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.BossBarDisplayData;
import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks the boss HUD: a mirror of the player's in the top-right corner, with a fill that
 * drains away from the portrait and turns orange while the boss is enraged, even quarter
 * notches, and a pale stretch of lost health that holds and then drains after a hit.
 */
class BossHealthBarTest {
    private static final int SCREEN_WIDTH = 960;
    private final BossHealthBar bar = new BossHealthBar(SCREEN_WIDTH,
            Map.of("werebear", "werebear-face.png"));

    private static BossBarDisplayData boss(int health, boolean enraged) {
        return new BossBarDisplayData("werebear", "Werebear", health, 20, enraged);
    }

    private static BossBarDisplayData boss(int health, int maxHealth) {
        return new BossBarDisplayData("werebear", "Werebear", health, maxHealth, false);
    }

    private static BufferedImage draw(BossHealthBar bar, BossBarDisplayData values) {
        BufferedImage canvas = new BufferedImage(SCREEN_WIDTH, 140, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            bar.draw(graphics, values);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    /** A pixel in the fill's middle row, the given distance left of the fill's right end. */
    private int fillPixel(BufferedImage canvas, int fromRight) {
        int middleRow = BossHealthBar.HUD_MARGIN + BossHealthBar.FILL_TOP + 10;
        return canvas.getRGB(bar.fillRight() - fromRight, middleRow);
    }

    @Test
    void hudMirrorsThePlayersInTheTopRightCorner() {
        assertEquals(SCREEN_WIDTH - 12 - 96, bar.panelLeft());
        assertEquals(bar.panelLeft() + 16 - BossHealthBar.FRAME_WIDTH, bar.frameLeft());
        assertTrue(bar.frameLeft() > EnemyWaveLayer.HEAL_POPUP_LEFT + 100);
        assertEquals(bar.frameLeft() + 8 + 232 - 4, bar.fillRight());
    }

    @Test
    void fillIsAnchoredAtThePortraitAndDrainsAwayFromIt() {
        BufferedImage half = draw(bar, boss(10, false));
        int nearPortrait = fillPixel(half, 5);
        int farEnd = fillPixel(half, PlayerHealthHud.FILL_FULL_WIDTH - 5);
        BufferedImage full = draw(bar, boss(20, false));

        assertNotEquals(nearPortrait, farEnd);
        assertEquals(nearPortrait, fillPixel(full, 5));
        assertNotEquals(farEnd, fillPixel(full, PlayerHealthHud.FILL_FULL_WIDTH - 5));
    }

    @Test
    void notchesSplitTheBarIntoEqualQuartersOnThePixelGrid() {
        int fillRight = bar.fillRight();
        for (int part = 1; part < BossHealthBar.NOTCH_PARTS; part++) {
            int gap = BossHealthBar.notchX(fillRight, part - 1)
                    - BossHealthBar.notchX(fillRight, part);
            assertEquals(56, gap);
            assertEquals(0, gap % PlayerHealthHud.FILL_STEP);
        }
    }

    @Test
    void fullBarLooksTheSameWhateverTheMaximumHealth() {
        // No segment per point of health, so 20, 25 and 30 health draw the same bar (only the
        // "n / n" text in the middle differs). Compare the quarter nearest the far end.
        BufferedImage twenty = draw(new BossHealthBar(SCREEN_WIDTH), boss(20, 20));
        BufferedImage thirty = draw(new BossHealthBar(SCREEN_WIDTH), boss(30, 30));
        int middleRow = BossHealthBar.HUD_MARGIN + BossHealthBar.FILL_TOP + 10;
        int farEnd = bar.fillRight() - PlayerHealthHud.FILL_FULL_WIDTH;

        for (int x = farEnd; x < farEnd + PlayerHealthHud.FILL_FULL_WIDTH / 4; x++) {
            assertEquals(twenty.getRGB(x, middleRow), thirty.getRGB(x, middleRow), "x " + x);
        }
    }

    @Test
    void lostHealthHoldsAfterHitThenDrainsToTheFill() {
        BossHealthBar fresh = new BossHealthBar(SCREEN_WIDTH);
        int full = PlayerHealthHud.fillWidth(20, 20);
        int afterHit = PlayerHealthHud.fillWidth(14, 20);
        assertEquals(full, fresh.updateTrail(boss(20, false), full), 1e-9);

        assertEquals(full, fresh.updateTrail(boss(14, false), afterHit), 1e-9);
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES; frame++) {
            assertEquals(full, fresh.updateTrail(boss(14, false), afterHit), 1e-9);
        }
        assertEquals(full - BossHealthBar.TRAIL_DRAIN_PER_FRAME,
                fresh.updateTrail(boss(14, false), afterHit), 1e-9);
        for (int frame = 0; frame < 100; frame++) {
            fresh.updateTrail(boss(14, false), afterHit);
        }
        assertEquals(afterHit, fresh.updateTrail(boss(14, false), afterHit), 1e-9);
    }

    @Test
    void anotherHitRestartsTheHoldWithoutMovingTheStretch() {
        BossHealthBar fresh = new BossHealthBar(SCREEN_WIDTH);
        int full = PlayerHealthHud.fillWidth(20, 20);
        fresh.updateTrail(boss(20, false), full);
        fresh.updateTrail(boss(14, false), PlayerHealthHud.fillWidth(14, 20));
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES - 1; frame++) {
            fresh.updateTrail(boss(14, false), PlayerHealthHud.fillWidth(14, 20));
        }

        fresh.updateTrail(boss(11, false), PlayerHealthHud.fillWidth(11, 20));
        for (int frame = 0; frame < BossHealthBar.TRAIL_HOLD_FRAMES; frame++) {
            assertEquals(full, fresh.updateTrail(boss(11, false),
                    PlayerHealthHud.fillWidth(11, 20)), 1e-9);
        }
    }

    @Test
    void healingOrNewBossResetsTheStretchToTheFill() {
        BossHealthBar fresh = new BossHealthBar(SCREEN_WIDTH);
        fresh.updateTrail(boss(20, false), PlayerHealthHud.fillWidth(20, 20));
        fresh.updateTrail(boss(10, false), PlayerHealthHud.fillWidth(10, 20));

        // The boss returns with more health: a new bar, nothing lost yet.
        int returned = PlayerHealthHud.fillWidth(25, 25);
        assertEquals(returned, fresh.updateTrail(boss(25, 25), returned), 1e-9);
        int lower = PlayerHealthHud.fillWidth(5, 25);
        fresh.updateTrail(boss(5, 25), lower);
        assertEquals(returned, fresh.updateTrail(boss(5, 25), lower), 1e-9);
    }

    @Test
    void lostHealthIsDrawnPaleBetweenTheFillAndWhereItWas() {
        BossHealthBar fresh = new BossHealthBar(SCREEN_WIDTH);
        draw(fresh, boss(20, false));
        BufferedImage afterHit = draw(fresh, boss(10, false));
        BufferedImage settled = draw(new BossHealthBar(SCREEN_WIDTH), boss(10, false));
        int middleRow = BossHealthBar.HUD_MARGIN + BossHealthBar.FILL_TOP + 10;
        int inLostPart = bar.fillRight() - PlayerHealthHud.FILL_FULL_WIDTH + 10;

        int pale = afterHit.getRGB(inLostPart, middleRow);
        assertTrue(((pale >> 8) & 0xFF) > 150, "pale, not dark trough");
        assertNotEquals(pale, settled.getRGB(inLostPart, middleRow));
        assertTrue(BossHealthBar.toPale(BossHealthBar.toOrange(new BufferedImage(1, 1,
                BufferedImage.TYPE_INT_ARGB))).getRGB(0, 0) >>> 24 == 0, "keeps alpha");
    }

    @Test
    void enragedFillIsOrangeAndPortraitIsTinted() {
        BufferedImage calm = draw(bar, boss(20, false));
        BufferedImage enraged = draw(bar, boss(20, true));
        int calmFill = fillPixel(calm, 5);
        int enragedFill = fillPixel(enraged, 5);

        // Orange keeps the red but gains green.
        assertEquals((calmFill >> 16) & 0xFF, (enragedFill >> 16) & 0xFF);
        assertTrue(((enragedFill >> 8) & 0xFF) > ((calmFill >> 8) & 0xFF));
        int portraitX = bar.panelLeft() + 48;
        assertNotEquals(calm.getRGB(portraitX, 60), enraged.getRGB(portraitX, 60));
    }

    @Test
    void bossWithoutPortraitShowsAnEmptyPanel() {
        BossHealthBar noPortraits = new BossHealthBar(SCREEN_WIDTH);
        int portraitX = noPortraits.panelLeft() + 48;

        BufferedImage withPortrait = draw(bar, boss(20, false));
        BufferedImage without = draw(noPortraits, boss(20, false));

        assertNotEquals(withPortrait.getRGB(portraitX, 60), without.getRGB(portraitX, 60));
    }

    @Test
    void orangeFillKeepsAlphaAndRed() {
        BufferedImage red = new BufferedImage(2, 1, BufferedImage.TYPE_INT_ARGB);
        red.setRGB(0, 0, 0xFFEE4049);
        red.setRGB(1, 0, 0x00000000);

        BufferedImage orange = BossHealthBar.toOrange(red);

        assertEquals(0xFF, orange.getRGB(0, 0) >>> 24);
        assertEquals(0xEE, (orange.getRGB(0, 0) >> 16) & 0xFF);
        assertEquals(Math.round(0xEE * 0.55), (orange.getRGB(0, 0) >> 8) & 0xFF);
        assertEquals(0, orange.getRGB(1, 0) >>> 24);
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
        assertEquals(fillPixel(draw(bar, boss(20, false)), 5), fillPixel(withBoss, 5));
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0,
                image.getWidth());
    }

    private static BufferedImage paintHud(EnemyWaveLayer layer, EnemyWaveState state) {
        BufferedImage canvas = new BufferedImage(SCREEN_WIDTH, 140, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            layer.paintHud(graphics, state);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }
}
