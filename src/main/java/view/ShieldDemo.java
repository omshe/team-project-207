package view;

import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * The tutorial's blocking card: the Space key held down, the wizard holding the shield up on
 * the side it faces, and a skeleton archer whose arrow lands on the shield in a white flash.
 * The block breaks the shield, which comes back a moment later, and the loop starts again.
 * The shield is drawn as {@link ShieldLayer} draws it in the arena.
 */
final class ShieldDemo {
    /** The card's width, in pixels. */
    static final int WIDTH = 912;
    /** The card's height, in pixels. */
    static final int HEIGHT = 84;
    /** How long one loop lasts: three seconds. */
    static final int LOOP_TICKS = 180;
    /** How long the white flash fades for after a block, as in the arena. */
    static final int FLASH_TICKS = 12;
    /** How long the shield stays broken after a block; shorter than the arena's 5 seconds. */
    static final int BROKEN_TICKS = 60;

    private static final String KEY_LABEL = "Space";
    private static final int KEY_LEFT = 60;
    private static final int KEY_WIDTH = 168;
    private static final int KEY_HEIGHT = 40;
    private static final Color KEY_FACE = new Color(64, 52, 96);
    private static final Color KEY_LABEL_COLOR = TitleMenuItem.LABEL;
    private static final Color KEY_OUTLINE = new Color(22, 12, 34);
    private static final int KEY_OUTLINE_WIDTH = 2;
    private static final float KEY_SIZE = GameFonts.TEXT_GRID * 2;
    private static final Color STAGE = new Color(20, 13, 34);
    private static final int STAGE_LEFT = 280;
    private static final int GROUND_INSET = 10;
    private static final int WIZARD_X = 420;
    private static final int ARCHER_X = 740;

    // The shield on the wizard, matching ShieldLayer: the player's 48-pixel box, the shield
    // 14 pixels toward the facing side and 6 below the box's centre, at 4x its art.
    private static final String SHIELD_SPRITE = "/sprites/effects/shield/shield.png";
    private static final String FLASH_SPRITE = "/sprites/effects/shield/shield-flash.png";
    private static final int SHIELD_WIDTH = 7;
    private static final int SHIELD_HEIGHT = 8;
    private static final int FLASH_SIZE = 8;
    private static final int PLAYER_SIZE = 48;
    private static final int SHIELD_SCALE = 4;
    private static final int FORWARD_OFFSET = 14;
    private static final int DROP_OFFSET = 6;

    // The archer at the arena's 2x, lined up on its idle frames (body x 42..62, feet row 58),
    // releasing its arrow from the bow on tick 36 of the attack, as in the arena.
    private static final String ARCHER_IDLE =
            "/sprites/enemy/skeleton-archer/skeleton-archer-idle.png";
    private static final String ARCHER_ATTACK =
            "/sprites/enemy/skeleton-archer/skeleton-archer-attack.png";
    private static final int FRAME_SIZE = 100;
    private static final int ARCHER_SCALE = 2;
    private static final double ARCHER_BODY_X = 52;
    private static final int ARCHER_FEET_ROW = 59;
    private static final int ARCHER_SHADOW = 40;
    private static final int ARCHER_TICKS_PER_FRAME = 6;
    private static final int ARCHER_IDLE_TICKS = 10;
    private static final int RELEASE_TICK = 36;
    private static final double BOW_X = 64;
    private static final double BOW_Y = 49;
    private static final double ARROW_SPEED = 6;

    private final CastingWizard wizard;
    private final AnchoredFigure archer = new AnchoredFigure(ARCHER_BODY_X, ARCHER_FEET_ROW,
            ARCHER_SCALE, true, ARCHER_SHADOW);
    private final SpriteSheet archerIdle = new SpriteSheet(ARCHER_IDLE, FRAME_SIZE, FRAME_SIZE);
    private final SpriteSheet archerAttack =
            new SpriteSheet(ARCHER_ATTACK, FRAME_SIZE, FRAME_SIZE);
    private final BufferedImage shield =
            new SpriteSheet(SHIELD_SPRITE, SHIELD_WIDTH, SHIELD_HEIGHT).getFrame(0);
    private final BufferedImage flash =
            new SpriteSheet(FLASH_SPRITE, FLASH_SIZE, FLASH_SIZE).getFrame(0);
    private final ArrowSprite arrow = new ArrowSprite();
    private final Font keyFont = GameFonts.bold(KEY_SIZE);
    private final int hitTick;

    /**
     * Creates the card.
     *
     * @param wizard draws the wizard; may be shared with the spell cards
     * @throws IllegalStateException if a sprite is missing from the classpath
     */
    ShieldDemo(CastingWizard wizard) {
        this.wizard = wizard;
        // The card is always the same size, so the arrow always takes as long to arrive.
        double bowX = archer.toScreen(BOW_X, BOW_Y, ARCHER_X, 0).getX();
        double shieldFront = WIZARD_X + FORWARD_OFFSET + SHIELD_WIDTH * SHIELD_SCALE / 2.0;
        this.hitTick = RELEASE_TICK + (int) Math.ceil((bowX - shieldFront) / ARROW_SPEED);
    }

    /**
     * Returns when the arrow lands on the shield.
     *
     * @return ticks into each loop; after the archer releases it and before the loop ends
     */
    int hitTick() {
        return hitTick;
    }

    /**
     * Returns whether the shield is up at a moment of the loop.
     *
     * @param loopTick ticks into the loop, from 0 to {@link #LOOP_TICKS} - 1
     * @return {@code false} for {@link #BROKEN_TICKS} ticks from the block, otherwise
     *     {@code true}
     */
    boolean isShieldRaised(int loopTick) {
        return loopTick < hitTick || loopTick >= hitTick + BROKEN_TICKS;
    }

    /**
     * Returns how strong the block's white flash is at a moment of the loop.
     *
     * @param loopTick ticks into the loop, from 0 to {@link #LOOP_TICKS} - 1
     * @return 1 at the block, fading to 0 over {@link #FLASH_TICKS} ticks; 0 at other times
     */
    double flashStrength(int loopTick) {
        int sinceHit = loopTick - hitTick;
        if (sinceHit < 0 || sinceHit >= FLASH_TICKS) {
            return 0;
        }
        return 1 - sinceHit / (double) FLASH_TICKS;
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
        drawKey(graphics, left + KEY_LEFT, top + (HEIGHT - KEY_HEIGHT) / 2);
        Rectangle stage = new Rectangle(left + STAGE_LEFT, top + StoneFrame.INSET,
                WIDTH - STAGE_LEFT - StoneFrame.INSET, HEIGHT - StoneFrame.INSET * 2);
        Graphics2D stageGraphics = (Graphics2D) graphics.create();
        try {
            stageGraphics.clip(stage);
            stageGraphics.setColor(STAGE);
            stageGraphics.fill(stage);
            stageGraphics.translate(left, 0);
            drawScene(stageGraphics, stage.y + stage.height - GROUND_INSET, tick);
        } finally {
            stageGraphics.dispose();
        }
    }

    /** Draws the wizard, the shield, the archer and the arrow, with x measured from the card. */
    private void drawScene(Graphics2D graphics, int ground, int tick) {
        int loopTick = tick % LOOP_TICKS;
        wizard.drawIdle(graphics, tick, WIZARD_X, ground);
        double shieldX = WIZARD_X + FORWARD_OFFSET;
        double shieldY = ground - PLAYER_SIZE / 2.0 + DROP_OFFSET;
        if (isShieldRaised(loopTick)) {
            drawCentred(graphics, shield, shieldX, shieldY);
        }
        double strength = flashStrength(loopTick);
        if (strength > 0) {
            Composite original = graphics.getComposite();
            graphics.setComposite(AlphaComposite.SrcOver.derive((float) strength));
            drawCentred(graphics, flash, shieldX, shieldY);
            graphics.setComposite(original);
        }
        int attackTicks = archerAttack.getFrameCount() * ARCHER_TICKS_PER_FRAME;
        if (loopTick < attackTicks) {
            archer.draw(graphics, archerAttack.getFrame(loopTick / ARCHER_TICKS_PER_FRAME),
                    ARCHER_X, ground);
        } else {
            archer.draw(graphics, archerIdle.getFrame(tick / ARCHER_IDLE_TICKS), ARCHER_X,
                    ground);
        }
        if (loopTick >= RELEASE_TICK && loopTick < hitTick) {
            Point2D bow = archer.toScreen(BOW_X, BOW_Y, ARCHER_X, ground);
            double progress = (loopTick - RELEASE_TICK) / (double) (hitTick - RELEASE_TICK);
            double shieldFront = shieldX + SHIELD_WIDTH * SHIELD_SCALE / 2.0;
            double x = bow.getX() + (shieldFront - bow.getX()) * progress;
            double y = bow.getY() + (shieldY - bow.getY()) * progress;
            arrow.draw(graphics, new EnemyProjectileDisplayData((int) Math.round(x),
                    (int) Math.round(y), Math.PI));
        }
    }

    /** Draws the held Space key: a lit stone key with its name on it. */
    private void drawKey(Graphics2D graphics, int left, int top) {
        StoneFrame.draw(graphics, left, top, KEY_WIDTH, KEY_HEIGHT, KEY_FACE);
        int baseline = top + (KEY_HEIGHT + graphics.getFontMetrics(keyFont).getAscent()) / 2;
        PixelText.drawCentered(graphics, keyFont, KEY_LABEL, left + KEY_WIDTH / 2, baseline,
                KEY_LABEL_COLOR, KEY_OUTLINE, KEY_OUTLINE_WIDTH);
    }

    /** Draws an image at the shield's scale, centred on a point, facing right. */
    private static void drawCentred(Graphics2D graphics, BufferedImage image, double centerX,
                                    double centerY) {
        int width = image.getWidth() * SHIELD_SCALE;
        int height = image.getHeight() * SHIELD_SCALE;
        graphics.drawImage(image, (int) Math.round(centerX - width / 2.0),
                (int) Math.round(centerY - height / 2.0), width, height, null);
    }
}
