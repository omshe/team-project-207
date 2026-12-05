package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Draws a small health bar just above a damaged enemy, as wide as its hitbox, following
 * {@code docs/ui/health-bars/README.md}: an outlined dark trough with a red fill inside it.
 *
 * <p>An enemy at full health gets no bar, so a screen of untouched enemies stays uncluttered
 * (and 1-health enemies, which die to any hit, never show one). A boss never gets one either:
 * its health has its own large bar at the top of the screen ({@link BossHealthBar}). Once
 * damaged, the bar is split into one segment per point of health, so it shows how many hits are
 * left.
 */
public class EnemyHealthBar {
    /** Bar height, and the gap between the bar's bottom edge and the hitbox's top edge. */
    static final int BAR_HEIGHT = 6;
    static final int GAP_ABOVE_HITBOX = 2;
    /** Width of the outline on each side of the fill. */
    private static final int BORDER = 1;
    /** Segments narrower than this are too crowded to divide, so no dividers are drawn. */
    static final int MIN_SEGMENT_WIDTH = 3;
    private static final Color DIVIDER_COLOR = new Color(31, 26, 26);

    private final BufferedImage empty = HudImage.load("enemy-health-bar-empty.png");
    private final BufferedImage fill = HudImage.load("enemy-health-bar-fill.png");

    /**
     * Returns how wide the red fill is for the given health.
     *
     * @param health     current health, 0 or more
     * @param maxHealth  starting health, at least 1
     * @param innerWidth width available inside the outline, in pixels
     * @return {@code innerWidth x health / maxHealth}, rounded; at least 1 while health is above
     *     0, and 0 at 0 health
     */
    static int fillWidth(int health, int maxHealth, int innerWidth) {
        if (health <= 0) {
            return 0;
        }
        int width = (int) Math.round((double) innerWidth * health / maxHealth);
        return Math.max(1, Math.min(innerWidth, width));
    }

    /**
     * Returns whether an enemy shows a health bar.
     *
     * @param enemy the enemy's display values
     * @return {@code true} if it is alive, not a boss, and has lost some health
     */
    static boolean showsBar(EnemyDisplayData enemy) {
        return !enemy.isDefeated() && !enemy.isBoss()
                && enemy.getHealth() < enemy.getMaxHealth();
    }

    /**
     * Draws the bar above one enemy, if it shows one (see {@link #showsBar}).
     *
     * @param graphics where to draw
     * @param enemy    the enemy's display values
     */
    public void draw(Graphics2D graphics, EnemyDisplayData enemy) {
        if (!showsBar(enemy)) {
            return;
        }
        int left = enemy.getX();
        int top = enemy.getY() - GAP_ABOVE_HITBOX - BAR_HEIGHT;
        int width = enemy.getWidth();
        graphics.drawImage(empty, left, top, width, BAR_HEIGHT, null);

        int innerWidth = width - 2 * BORDER;
        int fillWidth = fillWidth(enemy.getHealth(), enemy.getMaxHealth(), innerWidth);
        if (fillWidth > 0) {
            // Take the matching share of the fill image, so a wider enemy stretches it evenly.
            int sourceWidth = Math.max(1, fill.getWidth() * fillWidth / innerWidth);
            int fillLeft = left + BORDER;
            int fillTop = top + BORDER;
            graphics.drawImage(fill, fillLeft, fillTop, fillLeft + fillWidth,
                    fillTop + fill.getHeight(), 0, 0, sourceWidth, fill.getHeight(), null);
        }
        drawDividers(graphics, enemy.getMaxHealth(), left + BORDER, top + BORDER, innerWidth);
    }

    /**
     * Splits the inside of the bar into one segment per point of health, with a 1 px divider at
     * the end of every segment but the last, exactly where the fill ends at that health.
     */
    private void drawDividers(Graphics2D graphics, int maxHealth, int innerLeft, int innerTop,
                              int innerWidth) {
        if (maxHealth < 2 || innerWidth / maxHealth < MIN_SEGMENT_WIDTH) {
            return;
        }
        graphics.setColor(DIVIDER_COLOR);
        for (int segment = 1; segment < maxHealth; segment++) {
            int boundary = innerLeft + fillWidth(segment, maxHealth, innerWidth);
            graphics.fillRect(boundary, innerTop, 1, fill.getHeight());
        }
    }
}
