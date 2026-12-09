package view;

import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.enemy_wave.WaveBannerDisplayData;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Map;

/**
 * Draws the mob-wave part of the screen: the danger zones of blows being wound up, every
 * enemy, their missiles (arrows, shockwaves) and health bars in the world, and on top of it the
 * wave's HUD: the wave badge tucked under the player's health bar, the announcement as a wave
 * starts (its heading, or the boss warning when it brings a boss), the boss health bar along
 * the bottom while a boss is alive, and any status message. {@code GamePanel} calls it while
 * painting. It only reads the {@link EnemyWaveViewModel}; it never changes the game.
 *
 * <p>For checking collisions by eye, it can also outline each living enemy's hitbox (see
 * {@link #toggleHitboxOverlay()}). Defeated enemies have no hitbox, so they get no outline.
 */
public class EnemyWaveLayer {
    /** The game window's size, used by {@link #paint(Graphics2D)}. */
    static final int DEFAULT_SCREEN_WIDTH = 960;
    static final int DEFAULT_SCREEN_HEIGHT = 640;
    // The wave badge sits under the player's health bar, right of the shield's recharge icon
    // (which ends at x = 141), and level with the bottom of the wizard's panel (y = 108).
    static final int BADGE_LEFT = 152;
    static final int BADGE_BASELINE = 104;
    private static final int OUTLINE_WIDTH = 2;
    private static final int MESSAGE_GAP = 20;
    private static final Font BADGE_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 2);
    private static final Font MESSAGE_FONT = GameFonts.text(GameFonts.TEXT_GRID * 2);
    private static final Color BADGE_COLOR = new Color(255, 236, 200);
    private static final Color MESSAGE_COLOR = new Color(255, 176, 64);
    private static final Color HITBOX_COLOR = Color.CYAN;
    // The wave-clear reward ("+1 HP") pops up just right of the health bar (which ends at
    // x = 348), rises a little and fades out over 1.5 seconds.
    static final int HEAL_POPUP_TICKS = 90;
    static final int HEAL_POPUP_LEFT = 356;
    private static final int HEAL_POPUP_BASELINE = 64;
    private static final int HEAL_POPUP_RISE = 12;
    private static final Font HEAL_FONT = GameFonts.bold(GameFonts.TEXT_GRID * 2);
    private static final Color HEAL_COLOR = new Color(110, 230, 110);
    private static final Color HUD_OUTLINE_COLOR = new Color(31, 26, 26);
    // A danger zone is a see-through red patch with a firmer red edge, drawn on the ground.
    static final Color DANGER_FILL = new Color(220, 40, 30, 70);
    private static final Color DANGER_EDGE = new Color(235, 60, 45, 170);

    private final EnemyWaveViewModel viewModel;
    private final Map<String, EnemySprite> sprites;
    private final EnemyHealthBar healthBar;
    private final Map<String, MissileSprite> projectileSprites;
    private final BossHealthBar bossBar;
    private final WaveBanner waveBanner = new WaveBanner();
    private final BossWarningBanner bossWarning = new BossWarningBanner();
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
        this(viewModel, sprites, healthBar, arrowSprite, new BossHealthBar());
    }

    /**
     * Creates the layer for several kinds of mob, with a boss bar.
     *
     * @param viewModel   the mob-wave view model to read
     * @param sprites     how to draw each kind of mob, by type ID
     * @param healthBar   how to draw each damaged enemy's health
     * @param arrowSprite how to draw the mobs' arrows
     * @param bossBar     how to draw a living boss's health along the bottom of the screen
     */
    public EnemyWaveLayer(EnemyWaveViewModel viewModel, Map<String, EnemySprite> sprites,
                          EnemyHealthBar healthBar, ArrowSprite arrowSprite,
                          BossHealthBar bossBar) {
        this(viewModel, sprites, healthBar,
                Map.<String, MissileSprite>of(EnemyProjectileDisplayData.ARROW, arrowSprite),
                bossBar);
    }

    /**
     * Creates the layer for several kinds of mob and missile, with a boss bar.
     *
     * @param viewModel         the mob-wave view model to read
     * @param sprites           how to draw each kind of mob, by type ID
     * @param healthBar         how to draw each damaged enemy's health
     * @param projectileSprites how to draw each kind of missile, by type ID; a missile of a
     *                          kind not listed is drawn as an arrow if arrows are listed, and
     *                          not drawn otherwise
     * @param bossBar           how to draw a living boss's health at the bottom of the screen
     */
    public EnemyWaveLayer(EnemyWaveViewModel viewModel, Map<String, EnemySprite> sprites,
                          EnemyHealthBar healthBar,
                          Map<String, MissileSprite> projectileSprites,
                          BossHealthBar bossBar) {
        this.bossBar = bossBar;
        this.viewModel = viewModel;
        this.sprites = Map.copyOf(sprites);
        this.healthBar = healthBar;
        this.projectileSprites = Map.copyOf(projectileSprites);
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
     * Paints the latest snapshot on a screen the size of the game window.
     *
     * @param graphics where to draw
     */
    public void paint(Graphics2D graphics) {
        EnemyWaveState state = paintWorld(graphics);
        paintHud(graphics, state, DEFAULT_SCREEN_WIDTH, DEFAULT_SCREEN_HEIGHT);
    }

    /**
     * Returns the snapshot drawn in world space so its heading can be drawn above the scene.
     *
     * @param graphics where to draw, in world coordinates
     * @return the wave snapshot that was drawn
     */
    EnemyWaveState paintWorld(Graphics2D graphics) {
        EnemyWaveState state = viewModel.getState();

        // Danger zones lie on the ground, under every mob and missile.
        for (EnemyDisplayData enemy : state.getEnemies()) {
            if (enemy.hasDangerZone()) {
                paintDangerZone(graphics, enemy.getDangerZone());
            }
        }
        for (EnemyDisplayData enemy : state.getEnemies()) {
            spriteFor(enemy).draw(graphics, enemy, state.getAnimationTick());
        }
        for (EnemyProjectileDisplayData missile : state.getProjectiles()) {
            MissileSprite sprite = projectileSpriteFor(missile);
            if (sprite != null) {
                sprite.draw(graphics, missile);
            }
        }
        for (EnemyDisplayData enemy : state.getEnemies()) {
            healthBar.draw(graphics, enemy);
        }
        if (showHitboxes) {
            paintHitboxes(graphics, state);
        }
        return state;
    }

    /** The sprite for a missile's kind, falling back to the arrow; {@code null} if neither. */
    private MissileSprite projectileSpriteFor(EnemyProjectileDisplayData missile) {
        MissileSprite sprite = projectileSprites.get(missile.getTypeId());
        if (sprite == null) {
            sprite = projectileSprites.get(EnemyProjectileDisplayData.ARROW);
        }
        return sprite;
    }

    /** Shades the area a blow being wound up will hit, so the player can step out of it. */
    private static void paintDangerZone(Graphics2D graphics, EnemyDisplayData.Area zone) {
        graphics.setColor(DANGER_FILL);
        graphics.fillRect(zone.getLeft(), zone.getTop(), zone.getWidth(), zone.getHeight());
        graphics.setColor(DANGER_EDGE);
        graphics.drawRect(zone.getLeft(), zone.getTop(), zone.getWidth() - 1,
                zone.getHeight() - 1);
    }

    /**
     * Paints the wave's HUD over the scene, in screen coordinates.
     *
     * @param graphics     where to draw
     * @param state        the snapshot to show
     * @param screenWidth  the screen's width, in pixels
     * @param screenHeight the screen's height, in pixels
     */
    void paintHud(Graphics2D graphics, EnemyWaveState state, int screenWidth,
                  int screenHeight) {
        PixelText.draw(graphics, BADGE_FONT, state.getWaveLabel(), BADGE_LEFT, BADGE_BASELINE,
                BADGE_COLOR, HUD_OUTLINE_COLOR, OUTLINE_WIDTH);
        PixelText.draw(graphics, MESSAGE_FONT, state.getStatusMessage(), BADGE_LEFT,
                BADGE_BASELINE + MESSAGE_GAP, MESSAGE_COLOR, HUD_OUTLINE_COLOR, OUTLINE_WIDTH);

        paintHealPopup(graphics, state);
        if (state.hasBossBar()) {
            bossBar.draw(graphics, state.getBossBar(), screenWidth, screenHeight);
        }
        paintAnnouncement(graphics, state.getWaveBanner(), screenWidth, screenHeight);
    }

    /** Plays the boss warning as a boss wave starts, or the wave's heading for any other. */
    private void paintAnnouncement(Graphics2D graphics, WaveBannerDisplayData banner,
                                   int screenWidth, int screenHeight) {
        if (banner.hasBossWarning()) {
            bossWarning.draw(graphics, banner.getBossWarning(), banner.getTicksSinceStart(),
                    screenWidth, screenHeight);
        } else {
            waveBanner.draw(graphics, banner.getHeadline(), banner.getTicksSinceStart(),
                    screenWidth, screenHeight);
        }
    }

    /**
     * Shows the latest wave-clear reward beside the health bar for a moment: it rises a little
     * and fades out, so the extra health does not go unnoticed.
     */
    private static void paintHealPopup(Graphics2D graphics, EnemyWaveState state) {
        long age = state.getTicksSinceHeal();
        if (state.getHealText().isEmpty() || age >= HEAL_POPUP_TICKS) {
            return;
        }
        double progress = (double) age / HEAL_POPUP_TICKS;
        int alpha = (int) Math.round(255 * (1 - progress));
        int baseline = HEAL_POPUP_BASELINE - (int) Math.round(HEAL_POPUP_RISE * progress);
        PixelText.draw(graphics, HEAL_FONT, state.getHealText(), HEAL_POPUP_LEFT, baseline,
                withAlpha(HEAL_COLOR, alpha), withAlpha(HUD_OUTLINE_COLOR, alpha),
                OUTLINE_WIDTH);
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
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
