package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Draws a small health bar just above a living enemy, as wide as its hitbox, following
 * {@code docs/ui/health-bars/README.md}: an outlined dark trough with a red fill inside it.
 */
public class EnemyHealthBar {
    /** Bar height, and the gap between the bar's bottom edge and the hitbox's top edge. */
    static final int BAR_HEIGHT = 6;
    static final int GAP_ABOVE_HITBOX = 2;
    /** Width of the outline on each side of the fill. */
    private static final int BORDER = 1;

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
     * Draws the bar above one enemy. Defeated enemies get no bar.
     *
     * @param graphics where to draw
     * @param enemy    the enemy's display values
     */
    public void draw(Graphics2D graphics, EnemyDisplayData enemy) {
        if (enemy.isDefeated()) {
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
    }
}
