package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.game.GameState;
import interface_adapter.game.PlayerAnimation;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the heal effect played on the player after a wave-clear heal. */
class HealEffectSpriteTest {
    /** The player's 48 x 48 box, with its feet at y = 248. */
    private static final GameState PLAYER =
            new GameState(176, 200, 48, PlayerAnimation.IDLE, false, 0, 7, 10);

    private static final int LOOP_CENTER_X = 400;
    private static final int LOOP_FEET = 600;
    private static final int TITLE_SCALE = 6;

    private static EnemyWaveState wave(String healText, long ticksSinceHeal) {
        return new EnemyWaveState("Wave 2", "", List.of(), 0, List.of(), healText,
                ticksSinceHeal);
    }

    /** Draws the effect on an empty canvas and returns where it drew, or null if nowhere. */
    private static Rectangle drawnArea(EnemyWaveState wave) {
        BufferedImage canvas = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new HealEffectSprite().draw(graphics, PLAYER, wave);
        } finally {
            graphics.dispose();
        }
        return paintedArea(canvas);
    }

    /** Draws one looping frame with drawAt and returns where it drew, or null if nowhere. */
    private static Rectangle drawnAreaAt(int scale, int tick) {
        BufferedImage canvas = new BufferedImage(800, 800, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            new HealEffectSprite().drawAt(graphics, LOOP_CENTER_X, LOOP_FEET, scale, tick);
        } finally {
            graphics.dispose();
        }
        return paintedArea(canvas);
    }

    private static Rectangle paintedArea(BufferedImage canvas) {
        Rectangle area = null;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                if (new Color(canvas.getRGB(x, y), true).getAlpha() > 0) {
                    Rectangle pixel = new Rectangle(x, y, 1, 1);
                    if (area == null) {
                        area = pixel;
                    } else {
                        area = area.union(pixel);
                    }
                }
            }
        }
        return area;
    }

    @Test
    void playsForItsFourFramesAfterEachHeal() {
        assertTrue(HealEffectSprite.isPlaying(wave("+1 HP", 0)));
        assertTrue(HealEffectSprite.isPlaying(wave("+1 HP", HealEffectSprite.DURATION_TICKS - 1)));
        assertFalse(HealEffectSprite.isPlaying(wave("+1 HP", HealEffectSprite.DURATION_TICKS)));
        assertEquals(4 * HealEffectSprite.TICKS_PER_FRAME, HealEffectSprite.DURATION_TICKS);
    }

    @Test
    void nothingPlaysBeforeTheFirstHeal() {
        assertFalse(HealEffectSprite.isPlaying(wave("", 0)));
        assertEquals(null, drawnArea(wave("", 0)));
    }

    @Test
    void drawsCentredOnThePlayerWithItsRingAtTheirFeet() {
        Rectangle area = drawnArea(wave("+1 HP", 0));
        assertTrue(area != null, "nothing was drawn");
        double playerCenterX = PLAYER.getPlayerX() + PLAYER.getPlayerSize() / 2.0;
        assertEquals(playerCenterX, area.getCenterX(), 3);
        int feet = PLAYER.getPlayerY() + PLAYER.getPlayerSize();
        // The ring's lowest row is two sheet pixels (6 screen pixels) below the feet row.
        assertEquals(feet + 6, area.y + area.height, 3);
    }

    @Test
    void crossesRiseAsTheEffectPlays() {
        Rectangle first = drawnArea(wave("+1 HP", 0));
        Rectangle last = drawnArea(wave("+1 HP", HealEffectSprite.DURATION_TICKS - 1));
        assertTrue(last.y < first.y);
    }

    @Test
    void drawsNothingOnceItHasFinished() {
        assertEquals(null, drawnArea(wave("+1 HP", HealEffectSprite.DURATION_TICKS)));
    }

    @Test
    void drawAtMatchesTheInGameEffectAtTheSameScale() {
        Rectangle inGame = drawnArea(wave("+1 HP", 0));
        Rectangle looped = drawnAreaAt(3, 0);
        assertEquals(inGame.width, looped.width);
        assertEquals(inGame.height, looped.height);
    }

    @Test
    void drawAtScalesWithTheWizardAndKeepsTheRingAtTheirFeet() {
        Rectangle small = drawnAreaAt(3, 0);
        Rectangle large = drawnAreaAt(TITLE_SCALE, 0);
        assertEquals(small.width * 2, large.width, 2);
        assertEquals(LOOP_CENTER_X, large.getCenterX(), TITLE_SCALE);
        // The ring's lowest row is two sheet pixels below the feet row at any scale.
        assertEquals(LOOP_FEET + 2 * TITLE_SCALE, large.y + large.height, TITLE_SCALE);
    }

    @Test
    void drawAtLoopsOnceTheEffectHasPlayed() {
        assertEquals(drawnAreaAt(TITLE_SCALE, 0),
                drawnAreaAt(TITLE_SCALE, HealEffectSprite.DURATION_TICKS));
    }
}
