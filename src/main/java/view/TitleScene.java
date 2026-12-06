package view;

import interface_adapter.game.PlayerAnimation;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Paints the whole title screen behind the menu choices, back to front: the dungeon hall, the
 * torchlight, the mist, the wizard wrapped in the game's heal effect facing a slime and a
 * skeleton archer, rising sparks, the vignette, and the lettering. It is 960 x 640 pixels,
 * the game's view.
 */
final class TitleScene {
    /** The scene's width in pixels. */
    static final int WIDTH = TitleBackdrop.WIDTH;
    /** The scene's height in pixels. */
    static final int HEIGHT = TitleBackdrop.HEIGHT;

    private static final int WIZARD_X = 176;
    private static final int WIZARD_FEET = 506;
    private static final Color WIZARD_SHADOW = new Color(0, 0, 0, 120);
    private static final int WIZARD_SHADOW_WIDTH = 96;
    private static final int WIZARD_SHADOW_HEIGHT = 14;

    private static final int ENEMY_SCALE = 4;
    private static final int ARCHER_X = 866;
    private static final int ARCHER_FEET = 468;
    private static final int ARCHER_TICKS = 10;
    private static final int SLIME_X = 782;
    private static final int SLIME_FEET = 512;

    private final PlayerSprite wizard;
    private final TitleBackdrop backdrop = new TitleBackdrop();
    private final TitleLighting lighting = new TitleLighting(backdrop.flames());
    private final FogBank fog = new FogBank();
    private final HealEffectSprite heal = new HealEffectSprite();
    private final EmberDrift embers = new EmberDrift();
    private final TitleLettering lettering = new TitleLettering();
    private final TitleFigure archer = new TitleFigure(
            "/sprites/enemy/skeleton-archer/skeleton-archer-idle.png", ARCHER_TICKS,
            ENEMY_SCALE, true);
    private final TitleFigure slime = new TitleFigure("/sprites/enemy/slime/slime-idle.png",
            SlimeSprite.TICKS_PER_FRAME, ENEMY_SCALE, true);

    /**
     * Builds the scene.
     *
     * @param wizard draws the idle wizard; must have an IDLE animation
     * @throws IllegalStateException if a tile, sprite sheet or font is missing
     */
    TitleScene(PlayerSprite wizard) {
        this.wizard = wizard;
    }

    /**
     * Paints the scene as it looks at a moment.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param title    the game's name, written across the top
     * @param tick     animation tick, 60 per second
     */
    void draw(Graphics2D graphics, String title, int tick) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        backdrop.draw(graphics);
        lighting.drawGlow(graphics, tick);
        lighting.drawFlames(graphics, tick);
        fog.drawBack(graphics, tick);
        archer.draw(graphics, ARCHER_X, ARCHER_FEET, tick);
        slime.draw(graphics, SLIME_X, SLIME_FEET, tick);
        drawWizard(graphics, tick);
        embers.draw(graphics, tick);
        fog.drawFront(graphics, tick);
        lighting.drawMenuShade(graphics);
        lighting.drawVignette(graphics);
        lettering.drawTitle(graphics, title, WIDTH, tick);
        lettering.drawFooter(graphics, HEIGHT);
    }

    private void drawWizard(Graphics2D graphics, int tick) {
        graphics.setColor(WIZARD_SHADOW);
        graphics.fillOval(WIZARD_X - WIZARD_SHADOW_WIDTH / 2,
                WIZARD_FEET - WIZARD_SHADOW_HEIGHT / 2, WIZARD_SHADOW_WIDTH,
                WIZARD_SHADOW_HEIGHT);
        wizard.draw(graphics, PlayerAnimation.IDLE, tick, WIZARD_X, WIZARD_FEET, false);
        heal.drawAt(graphics, WIZARD_X, WIZARD_FEET, wizard.getScale(), tick);
    }
}
