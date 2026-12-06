package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Point2D;

/**
 * One spell on the tutorial: a stone card with the spell's name and the shape to draw for it
 * on the left, and on the right a little stage where the wizard casts it at slimes, over and
 * over. What happens on the stage after the cast comes from the card's {@link SpellDemo}.
 */
final class SpellCard {
    /** The card's width, in pixels. */
    static final int WIDTH = 452;
    /** The card's height, in pixels. */
    static final int HEIGHT = 128;
    /** How long one loop of the demo lasts: three seconds. */
    static final int LOOP_TICKS = 180;

    private static final int LABEL_WIDTH = 196;
    private static final float LABEL_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int LABEL_OUTLINE = 2;
    private static final int NAME_BASELINE = 28;
    private static final int GLYPH_TOP = 40;
    private static final int GLYPH_SIZE = 50;
    private static final int SHAPE_BASELINE = 116;
    private static final int DIVIDER_WIDTH = 2;
    private static final int DIVIDER_INSET = 14;
    private static final int STAGE_GAP = 6;
    /** The ground's height above the stage's bottom edge. */
    private static final int GROUND_INSET = 12;
    /** The wizard's distance from the stage's left edge. */
    private static final int WIZARD_X = 44;

    private static final Color NAME = TitleMenuItem.HIGHLIGHT;
    private static final Color SHAPE = new Color(196, 182, 226);
    private static final Color OUTLINE = new Color(22, 12, 34);
    private static final Color DIVIDER = new Color(92, 84, 124);
    private static final Color STAGE = new Color(20, 13, 34);

    private final String name;
    private final String shapeName;
    private final Shape glyph;
    private final SpellDemo demo;
    private final CastingWizard wizard;
    private final int delay;
    private final Font nameFont = GameFonts.bold(LABEL_SIZE);
    private final Font shapeFont = GameFonts.text(LABEL_SIZE);

    /**
     * Creates a card.
     *
     * @param name      the spell's name, such as "Fireball"
     * @param shapeName the shape's name, such as "Circle"
     * @param glyph     the shape to draw, inside a 1 x 1 box (see {@link SpellGlyph})
     * @param demo      what happens on the stage once the wizard casts
     * @param wizard    draws the wizard casting; may be shared between cards
     * @param delay     ticks the first cast waits, so cards side by side take turns
     */
    SpellCard(String name, String shapeName, Shape glyph, SpellDemo demo, CastingWizard wizard,
              int delay) {
        this.name = name;
        this.shapeName = shapeName;
        this.glyph = glyph;
        this.demo = demo;
        this.wizard = wizard;
        this.delay = delay;
    }

    /**
     * Returns the spell's name.
     *
     * @return the name shown at the top of the card
     */
    String name() {
        return name;
    }

    /**
     * Draws the card as it looks at a moment.
     *
     * @param graphics where to draw
     * @param left     the card's left edge
     * @param top      the card's top edge
     * @param tick     ticks since the tutorial opened; 0 or more
     */
    void draw(Graphics2D graphics, int left, int top, int tick) {
        StoneFrame.draw(graphics, left, top, WIDTH, HEIGHT, StoneFrame.FILL);
        int labelCenter = left + StoneFrame.INSET + LABEL_WIDTH / 2;
        PixelText.drawCentered(graphics, nameFont, name, labelCenter, top + NAME_BASELINE, NAME,
                OUTLINE, LABEL_OUTLINE);
        SpellGlyph.draw(graphics, glyph, labelCenter - GLYPH_SIZE / 2.0, top + GLYPH_TOP,
                GLYPH_SIZE);
        PixelText.drawCentered(graphics, shapeFont, shapeName, labelCenter,
                top + SHAPE_BASELINE, SHAPE, OUTLINE, LABEL_OUTLINE);
        int dividerX = left + StoneFrame.INSET + LABEL_WIDTH;
        graphics.setColor(DIVIDER);
        graphics.fillRect(dividerX, top + DIVIDER_INSET, DIVIDER_WIDTH,
                HEIGHT - DIVIDER_INSET * 2);
        int stageLeft = dividerX + DIVIDER_WIDTH + STAGE_GAP;
        Rectangle stage = new Rectangle(stageLeft, top + StoneFrame.INSET,
                left + WIDTH - StoneFrame.INSET - stageLeft, HEIGHT - StoneFrame.INSET * 2);
        drawStage(graphics, stage, Math.floorMod(tick - delay, LOOP_TICKS));
    }

    private void drawStage(Graphics2D graphics, Rectangle stage, int loopTick) {
        Graphics2D stageGraphics = (Graphics2D) graphics.create();
        try {
            stageGraphics.clip(stage);
            stageGraphics.setColor(STAGE);
            stageGraphics.fill(stage);
            int ground = stage.y + stage.height - GROUND_INSET;
            double wizardX = stage.x + WIZARD_X;
            wizard.drawCasting(stageGraphics, demo.motion(), loopTick, wizardX, ground);
            Point2D tip = wizard.staffTip(demo.motion(), wizardX, ground);
            demo.draw(stageGraphics, new DemoStage(stage, ground, tip), loopTick);
        } finally {
            stageGraphics.dispose();
        }
    }
}
