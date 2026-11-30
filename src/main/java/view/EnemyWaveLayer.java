package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Map;

/**
 * Draws the mob-wave part of the screen: every enemy, their arrows, health bars, the wave heading
 * (below the player's health HUD), and any status message. {@code GamePanel} calls it while
 * painting. It only reads the {@link EnemyWaveViewModel}; it never changes the game.
 *
 * <p>For checking collisions by eye, it can also outline each living enemy's hitbox (see
 * {@link #toggleHitboxOverlay()}). Defeated enemies have no hitbox, so they get no outline.
 */
public class EnemyWaveLayer {
    private static final int TEXT_MARGIN = 12;
    /** The heading sits under the player's health HUD, which ends at y = 108. */
    private static final int HEADING_TOP = 120;
    private static final Font HEADING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    private static final Font MESSAGE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    private static final Color HITBOX_COLOR = Color.CYAN;

    private final EnemyWaveViewModel viewModel;
    private final Map<String, EnemySprite> sprites;
    private final EnemyHealthBar healthBar;
    private final ArrowSprite arrowSprite;
    private volatile boolean showHitboxes;

    /**
     * Creates the layer for several kinds of mob.
     *
     * @param viewModel   the mob-wave view model to read
     * @param sprites     how to draw each kind of mob, by type ID
     * @param healthBar   how to draw each damaged enemy's health
     * @param arrowSprite how to draw the mobs' arrows
     */
    public EnemyWaveLayer(EnemyWaveViewModel viewModel, Map<String, EnemySprite> sprites,
                          EnemyHealthBar healthBar, ArrowSprite arrowSprite) {
        this.viewModel = viewModel;
        this.sprites = Map.copyOf(sprites);
        this.healthBar = healthBar;
        this.arrowSprite = arrowSprite;
    }

    /**
     * Subscribes to the view model so the given action runs whenever a new snapshot arrives.
     *
     * @param action what to do on a change, normally a repaint request; it runs on the
     *               game-loop thread, so it must be thread-safe ({@code repaint()} is)
     */
    public void whenStateChanges(Runnable action) {
        viewModel.addPropertyChangeListener(event -> action.run());
    }

    /** Turns the hitbox outlines on if they are off, or off if they are on. */
    public void toggleHitboxOverlay() {
        showHitboxes = !showHitboxes;
    }

    /**
     * Returns whether hitbox outlines are drawn.
     *
     * @return {@code true} if the overlay is on (it starts off)
     */
    public boolean isHitboxOverlayShown() {
        return showHitboxes;
    }

    /**
     * Paints the latest snapshot.
     *
     * @param graphics where to draw
     */
    public void paint(Graphics2D graphics) {
        // Read the volatile reference once so the whole frame uses one consistent snapshot.
        EnemyWaveState state = viewModel.getState();

        for (EnemyDisplayData enemy : state.getEnemies()) {
            spriteFor(enemy).draw(graphics, enemy, state.getAnimationTick());
        }
        for (EnemyProjectileDisplayData arrow : state.getProjectiles()) {
            arrowSprite.draw(graphics, arrow);
        }
        for (EnemyDisplayData enemy : state.getEnemies()) {
            healthBar.draw(graphics, enemy);
        }
        if (showHitboxes) {
            paintHitboxes(graphics, state);
        }

        graphics.setColor(Color.WHITE);
        graphics.setFont(HEADING_FONT);
        int headingBaseline = HEADING_TOP + graphics.getFontMetrics().getAscent();
        graphics.drawString(state.getWaveLabel(), TEXT_MARGIN, headingBaseline);

        graphics.setColor(Color.ORANGE);
        graphics.setFont(MESSAGE_FONT);
        int messageBaseline = headingBaseline + graphics.getFontMetrics().getHeight() + 4;
        graphics.drawString(state.getStatusMessage(), TEXT_MARGIN, messageBaseline);
    }

    /**
     * Finds the artwork for an enemy's kind.
     *
     * @throws IllegalStateException if no sprite is registered for its type ID
     */
    private EnemySprite spriteFor(EnemyDisplayData enemy) {
        EnemySprite sprite = sprites.get(enemy.getTypeId());
        if (sprite == null) {
            throw new IllegalStateException("No sprite for mob type " + enemy.getTypeId());
        }
        return sprite;
    }

    /** Outlines each living enemy's hitbox, exactly covering the pixels it occupies. */
    private static void paintHitboxes(Graphics2D graphics, EnemyWaveState state) {
        graphics.setColor(HITBOX_COLOR);
        for (EnemyDisplayData enemy : state.getEnemies()) {
            if (!enemy.isDefeated()) {
                // drawRect covers width + 1 pixels, so subtract one to stay on the box.
                graphics.drawRect(enemy.getX(), enemy.getY(), enemy.getWidth() - 1,
                        enemy.getHeight() - 1);
            }
        }
    }
}
