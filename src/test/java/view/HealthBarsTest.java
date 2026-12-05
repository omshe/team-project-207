package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.game.GameState;
import interface_adapter.game.PlayerAnimation;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/**
 * Checks the player's health HUD and the enemy health bars against the layout in
 * {@code docs/ui/health-bars/README.md}, drawing into an off-screen image.
 */
class HealthBarsTest {
    /** A row near the top of the HUD's red fill, above the health text. */
    private static final int FILL_ROW = 12 + 36 + 1;
    private static final int TEXT_ROW = 12 + 36 + 10;
    private static final int FILL_LEFT = 12 + 100;

    private static GameState stateWithHealth(int health) {
        return new GameState(400, 300, 48, PlayerAnimation.IDLE, false, 0, health, 10);
    }

    private static BufferedImage drawHud(int health) {
        BufferedImage canvas = new BufferedImage(400, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new PlayerHealthHud().draw(graphics, stateWithHealth(health));
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    private static boolean isRed(int argb) {
        Color color = new Color(argb, true);
        return color.getAlpha() == 255 && color.getRed() > color.getGreen() + 60
                && color.getRed() > color.getBlue() + 40;
    }

    @Test
    void playerFillIsProportionalAndSnapsToFourPixels() {
        assertEquals(224, PlayerHealthHud.fillWidth(10, 10));
        assertEquals(112, PlayerHealthHud.fillWidth(5, 10));
        assertEquals(24, PlayerHealthHud.fillWidth(1, 10));
        assertEquals(0, PlayerHealthHud.fillWidth(0, 10));
        for (int health = 0; health <= 10; health++) {
            assertEquals(0, PlayerHealthHud.fillWidth(health, 10) % 4);
        }
    }

    @Test
    void playerFillShowsAtLeastOneStepWhileAlive() {
        assertEquals(4, PlayerHealthHud.fillWidth(1, 1000));
    }

    @Test
    void hudFillsRedUpToTheHealthAndLeavesTheRestEmpty() {
        BufferedImage half = drawHud(5);

        assertTrue(isRed(half.getRGB(FILL_LEFT + 2, FILL_ROW)));
        assertTrue(isRed(half.getRGB(FILL_LEFT + 108, FILL_ROW)));
        assertTrue(!isRed(half.getRGB(FILL_LEFT + 114, FILL_ROW)));
        assertTrue(isRed(drawHud(10).getRGB(FILL_LEFT + 222, FILL_ROW)));
    }

    @Test
    void hudAtZeroHealthHasNoRedFill() {
        BufferedImage empty = drawHud(0);

        for (int x = FILL_LEFT; x < FILL_LEFT + 224; x++) {
            assertTrue(!isRed(empty.getRGB(x, FILL_ROW)), "red at x " + x);
        }
    }

    @Test
    void hudDrawsTheWoodenPanelInTheTopLeftCorner() {
        BufferedImage full = drawHud(10);

        assertEquals(255, new Color(full.getRGB(12 + 2, 12 + 48), true).getAlpha());
        assertEquals(0, new Color(full.getRGB(5, 5), true).getAlpha());
    }

    @Test
    void enemyFillIsProportionalWithAtLeastOnePixelWhileAlive() {
        assertEquals(54, EnemyHealthBar.fillWidth(1, 1, 54));
        assertEquals(18, EnemyHealthBar.fillWidth(1, 3, 54));
        assertEquals(1, EnemyHealthBar.fillWidth(1, 100, 54));
        assertEquals(0, EnemyHealthBar.fillWidth(0, 3, 54));
    }

    @Test
    void enemyBarSitsTwoPixelsAboveTheHitboxAndIsAsWideAsIt() {
        // Nearly full and too many segments to divide, so the fill is one solid red run.
        BufferedImage canvas = drawEnemyBar(99, 100);

        // The bar covers rows 92..97, then a 2 px gap above the hitbox at row 100.
        assertEquals(255, new Color(canvas.getRGB(100, 92), true).getAlpha());
        assertEquals(255, new Color(canvas.getRGB(155, 97), true).getAlpha());
        assertEquals(0, new Color(canvas.getRGB(120, 98), true).getAlpha());
        assertEquals(0, new Color(canvas.getRGB(120, 91), true).getAlpha());
        assertEquals(0, new Color(canvas.getRGB(156, 95), true).getAlpha());
        assertTrue(isRed(canvas.getRGB(150, 95)));
    }

    @Test
    void damagedEnemyBarIsOnlyPartlyFilled() {
        BufferedImage canvas = drawEnemyBar(1, 3);

        assertTrue(isRed(canvas.getRGB(105, 95)));
        assertTrue(!isRed(canvas.getRGB(150, 95)));
    }

    @Test
    void enemyAtFullHealthHasNoBar() {
        BufferedImage canvas = drawEnemyBar(3, 3);

        assertTrue(EnemyHealthBar.showsBar(
                new EnemyDisplayData(0, 0, 56, 34, false, false, false, 0, 2, 3,
                        "slime", false, 0)));
        for (int y = 90; y < 100; y++) {
            for (int x = 100; x < 156; x++) {
                assertEquals(0, new Color(canvas.getRGB(x, y), true).getAlpha());
            }
        }
    }

    @Test
    void damagedBossHasNoBarOverItsHead() {
        EnemyDisplayData.Status boss = new EnemyDisplayData.Status("", true, 5, false, 0, null,
                true);
        EnemyDisplayData damagedBoss = new EnemyDisplayData(0, 0, 63, 57, false, false, false, 0,
                12, 20, "werebear", false, 0, boss);

        assertTrue(damagedBoss.isBoss());
        assertFalse(EnemyHealthBar.showsBar(damagedBoss));
    }

    @Test
    void damagedEnemyBarIsSplitIntoOneSegmentPerHealth() {
        BufferedImage canvas = drawEnemyBar(2, 3);

        // Inside starts at x 101 and is 54 px wide, so segments end at 101 + 18 and 101 + 36.
        Color divider = new Color(canvas.getRGB(101 + 18, 95), true);
        assertTrue(!isRed(divider.getRGB()), "expected a divider at the first boundary");
        assertTrue(isRed(canvas.getRGB(101 + 17, 95)));
        assertTrue(isRed(canvas.getRGB(101 + 19, 95)));
    }

    @Test
    void playerBarIsDividedPerHealthWhenSegmentsAreWideEnough() {
        assertTrue(PlayerHealthHud.showsDividers(10));
        assertTrue(!PlayerHealthHud.showsDividers(1));
        assertTrue(!PlayerHealthHud.showsDividers(100));

        BufferedImage full = drawHud(10);
        int boundary = FILL_LEFT + PlayerHealthHud.fillWidth(1, 10);
        int dividerRed = new Color(full.getRGB(boundary, FILL_ROW)).getRed();
        int fillRed = new Color(full.getRGB(boundary + 3, FILL_ROW)).getRed();
        assertTrue(dividerRed < fillRed - 50, "expected a darker divider at the boundary");
    }

    @Test
    void playerHealthIsWrittenOverTheBar() {
        assertEquals("7 / 10", PlayerHealthHud.healthText(7, 10));

        BufferedImage hud = drawHud(7);
        boolean whiteText = false;
        for (int x = FILL_LEFT + 80; x < FILL_LEFT + 144; x++) {
            Color color = new Color(hud.getRGB(x, TEXT_ROW), true);
            if (color.getRed() > 230 && color.getGreen() > 230 && color.getBlue() > 230) {
                whiteText = true;
            }
        }
        assertTrue(whiteText, "expected white health text in the middle of the bar");
    }

    private static BufferedImage drawEnemyBar(int health, int maxHealth) {
        BufferedImage canvas = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new EnemyHealthBar().draw(graphics, new EnemyDisplayData(100, 100, 56, 34, false,
                    false, false, 0, health, maxHealth, "slime", false, 0));
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    @Test
    void defeatedEnemyHasNoBar() {
        BufferedImage canvas = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new EnemyHealthBar().draw(graphics,
                    new EnemyDisplayData(100, 100, 56, 34, false, false, true, 3, 0, 1,
                            "slime", false, 0));
        } finally {
            graphics.dispose();
        }

        for (int y = 90; y < 100; y++) {
            for (int x = 100; x < 156; x++) {
                assertEquals(0, new Color(canvas.getRGB(x, y), true).getAlpha());
            }
        }
    }
}
