package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/**
 * Paints the whole tutorial behind its Back choice: the title screen's torch-lit hall, the
 * heading, and two numbered steps. Step one says to draw a spell where it should fire, over a
 * card for each spell; step two says to hold Space to block, over the blocking card. It is
 * 960 x 640 pixels, the game's view.
 */
final class TutorialScene {
    /** The scene's width in pixels. */
    static final int WIDTH = TitleBackdrop.WIDTH;
    /** The scene's height in pixels. */
    static final int HEIGHT = TitleBackdrop.HEIGHT;
    /** Step one's instruction. */
    static final String CAST_STEP = "Draw your spell where you want it to fire";
    /** Step two's instruction. */
    static final String BLOCK_STEP = "Hold Space to block";
    /** Where the Back choice's top edge goes. */
    static final int BACK_TOP = 586;

    private static final int MARGIN = 24;
    private static final int CARD_GAP = 8;
    private static final float HEADING_SIZE = GameFonts.TITLE_GRID * 3;
    private static final int HEADING_BASELINE = 68;
    private static final int HEADING_OUTLINE = 4;
    private static final int HEADING_SHADOW_DROP = 6;
    private static final Color HEADING_SHADOW = new Color(70, 32, 112);
    private static final float STEP_SIZE = GameFonts.TEXT_GRID * 3;
    private static final int BADGE = 32;
    private static final int BADGE_GAP = 14;
    private static final int STEP_BASELINE = 28;
    /** How far below a step's top its cards start. */
    private static final int STEP_HEIGHT = 44;
    private static final int CAST_STEP_TOP = 104;
    private static final int BLOCK_STEP_TOP = 440;
    private static final int OUTLINE = 2;
    private static final Color INK = new Color(24, 12, 36);
    private static final Color STEP_COLOR = TitleMenuItem.LABEL;
    private static final Color NUMBER_COLOR = TitleLettering.GOLD;
    /** Ticks between one spell card's cast and the next one's, so they take turns. */
    private static final int CARD_DELAY = 30;
    private static final int COLUMNS = 2;

    private final TitleBackdrop backdrop = new TitleBackdrop();
    private final TitleLighting lighting = new TitleLighting(backdrop.flames());
    private final FogBank fog = new FogBank();
    private final EmberDrift embers = new EmberDrift();
    private final List<SpellCard> spells;
    private final ShieldDemo shield;
    private final Font headingFont = GameFonts.title(HEADING_SIZE);
    private final Font stepFont = GameFonts.bold(STEP_SIZE);

    /**
     * Builds the scene and loads its art.
     *
     * @throws IllegalStateException if a tile, sprite sheet or font is missing
     */
    TutorialScene() {
        CastingWizard wizard = new CastingWizard();
        ProjectileDemo crystal = new ProjectileDemo(new CrystalSprite(
                "/sprites/spells/crystal_burst/crystal-core-flight.png",
                "/sprites/spells/crystal_burst/crystal-core-shatter.png"));
        CrystalSprite shard = new CrystalSprite(
                "/sprites/spells/crystal_burst/crystal-shard-flight.png",
                "/sprites/spells/crystal_burst/crystal-shard-impact.png");
        spells = List.of(
                new SpellCard("Fireball", "Circle", SpellGlyph.circle(),
                        new ProjectileDemo(new FireballSprite()), wizard, 0),
                new SpellCard("Crystal Burst", "Diamond", SpellGlyph.diamond(),
                        new CrystalBurstDemo(crystal, shard), wizard, CARD_DELAY),
                new SpellCard("Chain Lightning", "Zigzag", SpellGlyph.zigzag(),
                        new ChainLightningDemo(new GoldSnapRenderer()), wizard, CARD_DELAY * 2),
                new SpellCard("Meteor Shower", "Star", SpellGlyph.star(),
                        new MeteorShowerDemo(new MeteorShowerSprite()), wizard,
                        CARD_DELAY * 3));
        shield = new ShieldDemo(wizard);
    }

    /**
     * Returns the spell cards, in the order they are laid out (left to right, then down).
     *
     * @return the cards; unmodifiable
     */
    List<SpellCard> spells() {
        return spells;
    }

    /**
     * Paints the scene as it looks at a moment.
     *
     * @param graphics where to draw, with the scene's top-left corner at the origin
     * @param title    the heading across the top
     * @param tick     ticks since the tutorial opened, 60 per second
     */
    void draw(Graphics2D graphics, String title, int tick) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        backdrop.draw(graphics);
        lighting.drawGlow(graphics, tick);
        lighting.drawFlames(graphics, tick);
        fog.drawBack(graphics, tick);
        embers.draw(graphics, tick);
        lighting.drawVignette(graphics);
        drawHeading(graphics, title);
        drawStep(graphics, 1, CAST_STEP, CAST_STEP_TOP);
        int cardsTop = CAST_STEP_TOP + STEP_HEIGHT;
        for (int index = 0; index < spells.size(); index++) {
            int left = MARGIN + (index % COLUMNS) * (SpellCard.WIDTH + CARD_GAP);
            int top = cardsTop + (index / COLUMNS) * (SpellCard.HEIGHT + CARD_GAP);
            spells.get(index).draw(graphics, left, top, tick);
        }
        drawStep(graphics, 2, BLOCK_STEP, BLOCK_STEP_TOP);
        shield.draw(graphics, MARGIN, BLOCK_STEP_TOP + STEP_HEIGHT, tick);
    }

    private void drawHeading(Graphics2D graphics, String title) {
        PixelText.drawCentered(graphics, headingFont, title, WIDTH / 2,
                HEADING_BASELINE + HEADING_SHADOW_DROP, HEADING_SHADOW, HEADING_SHADOW,
                HEADING_OUTLINE);
        PixelText.drawCentered(graphics, headingFont, title, WIDTH / 2, HEADING_BASELINE,
                TitleLettering.GOLD, INK, HEADING_OUTLINE);
    }

    /** Draws a step's number in a stone badge, with its instruction beside it. */
    private void drawStep(Graphics2D graphics, int number, String instruction, int top) {
        StoneFrame.draw(graphics, MARGIN, top, BADGE, BADGE, StoneFrame.FILL);
        int baseline = top + (BADGE + graphics.getFontMetrics(stepFont).getAscent()) / 2;
        PixelText.drawCentered(graphics, stepFont, Integer.toString(number), MARGIN + BADGE / 2,
                baseline, NUMBER_COLOR, INK, OUTLINE);
        int textLeft = MARGIN + BADGE + BADGE_GAP;
        PixelText.draw(graphics, stepFont, instruction, textLeft, top + STEP_BASELINE,
                STEP_COLOR, INK, OUTLINE);
    }
}
