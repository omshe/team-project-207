package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;

/**
 * Paints the death screen's world behind its results and choices: the title screen's dungeon
 * hall after the fight. The torches have burned down to embers, ash drifts down through a
 * blood-red mist, the slime and the skeleton archer still stand where they stood on the title
 * screen, and the wizard who stood opposite them falls and lies still while his ghost rises.
 * "You Died" is lettered in blood red where the game's name was. It is 960 x 640 pixels, the
 * game's view.
 *
 * <p>The scene plays a short opening from the moment the death screen appears (tick 0): the
 * wizard falls, then the title drops into place. It holds no state
 * between frames, so one scene can be shared by every run's death screen.
 */
public final class GameOverScene {
    /** The scene's width in pixels. */
    public static final int WIDTH = TitleBackdrop.WIDTH;
    /** The scene's height in pixels. */
    public static final int HEIGHT = TitleBackdrop.HEIGHT;
    /** The words across the top. */
    static final String TITLE = "You Died";

    /** The tick the wizard starts to fall. */
    static final int FALL_TICK = 24;
    /** The tick the title starts to drop into place. */
    static final int TITLE_TICK = 40;
    private static final int TITLE_TICKS = 26;
    private static final int TITLE_DROP = 30;
    private static final int TITLE_PIXEL = 5;

    private static final TitleLettering.Palette BLOOD = new TitleLettering.Palette(
            new Color(204, 36, 48), new Color(255, 116, 100), new Color(118, 12, 32),
            new Color(52, 4, 16), new Color(255, 196, 184, 110));

    private static final int WIZARD_X = 112;
    private static final int WIZARD_FEET = 548;
    /** Where the fallen body lies, for the cold light around it. */
    private static final int SOUL_SHIFT_X = 56;
    private static final int SOUL_RISE = 24;
    private static final int ENEMY_SCALE = 4;
    private static final int ARCHER_X = 866;
    private static final int ARCHER_FEET = 468;
    private static final int ARCHER_TICKS = 10;
    private static final int SLIME_X = 782;
    private static final int SLIME_FEET = 512;

    private final TitleBackdrop backdrop = new TitleBackdrop();
    private final DeathLighting lighting = new DeathLighting(backdrop.flames(),
            new Point(WIZARD_X + SOUL_SHIFT_X, WIZARD_FEET - SOUL_RISE));
    private final FogBank fog = FogBank.crimson();
    private final AshFall ash = new AshFall();
    private final TitleLettering lettering = new TitleLettering(BLOOD);
    private final FallenWizard wizard;
    private final TitleFigure archer = new TitleFigure(
            "/sprites/enemy/skeleton-archer/skeleton-archer-idle.png", ARCHER_TICKS,
            ENEMY_SCALE, true);
    private final TitleFigure slime = new TitleFigure("/sprites/enemy/slime/slime-idle.png",
            SlimeSprite.TICKS_PER_FRAME, ENEMY_SCALE, true);

    /**
     * Builds the scene. Share it: building it reads every tile and sprite it draws.
     *
     * @param wizard the title screen's wizard, whose scale the fallen wizard is drawn at
     * @throws IllegalStateException if a tile, sprite sheet or font is missing
     */
    public GameOverScene(PlayerSprite wizard) {
        this.wizard = new FallenWizard(wizard.getScale());
    }

    /**
     * Returns when the title has finished dropping into place.
     *
     * @return the first tick at which the title stays still
     */
    static int openingTicks() {
        return TITLE_TICK + TITLE_TICKS;
    }

    /**
     * Paints the scene as it looks at a moment.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param tick     ticks since the death screen appeared, 60 per second
     */
    void draw(Graphics2D graphics, int tick) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        backdrop.draw(graphics);
        lighting.drawGlow(graphics, tick);
        lighting.drawEmbers(graphics, tick);
        fog.drawBack(graphics, tick);
        archer.draw(graphics, ARCHER_X, ARCHER_FEET, tick);
        slime.draw(graphics, SLIME_X, SLIME_FEET, tick);
        wizard.draw(graphics, WIZARD_X, WIZARD_FEET, tick - FALL_TICK);
        wizard.drawGhost(graphics, WIZARD_X, WIZARD_FEET, tick - FALL_TICK);
        ash.draw(graphics, tick);
        fog.drawFront(graphics, tick);
        lighting.drawMenuShade(graphics);
        lighting.drawVignette(graphics);
        drawLettering(graphics, tick);
        lettering.drawFooter(graphics, HEIGHT);
    }

    /** The title drops in from above and fades up as it falls into place. */
    private void drawLettering(Graphics2D graphics, int tick) {
        double title = progress(tick - TITLE_TICK, TITLE_TICKS);
        if (title <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            double eased = 1 - Math.pow(1 - title, 3);
            int drop = (int) Math.round(TITLE_DROP * (1 - eased));
            g2.translate(0, -(drop - drop % TITLE_PIXEL));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) title));
            lettering.drawName(g2, TITLE, WIDTH, tick);
        } finally {
            g2.dispose();
        }
    }

    /** How far through a step of the opening a moment is, from 0 (not begun) to 1 (done). */
    private static double progress(int since, int length) {
        return Math.max(0, Math.min(1, since / (double) length));
    }
}
