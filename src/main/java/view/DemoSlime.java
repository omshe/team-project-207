package view;

import java.awt.Graphics2D;

/**
 * A slime standing in for the enemies in the tutorial's spell demos, at the arena's size and
 * facing the wizard. It idles, and flinches with its red hurt flash when a demo spell hits it.
 */
final class DemoSlime {
    /** How long the flinch lasts: four hurt frames. */
    static final int HURT_TICKS = 12;
    /** How far above its feet the slime's middle is, in screen pixels. */
    static final int MIDDLE_HEIGHT = 14;

    private static final String IDLE_SHEET = "/sprites/enemy/slime/slime-idle.png";
    private static final String HURT_SHEET = "/sprites/enemy/slime/slime-hurt.png";
    private static final int FRAME_SIZE = 100;
    private static final int HURT_FRAMES = 4;
    private static final int HURT_TICKS_PER_FRAME = HURT_TICKS / HURT_FRAMES;
    /** The arena draws slimes at about twice their art's size. */
    private static final int SCALE = 2;
    /** The body's centre and the row under it, in sheet pixels (both sheets fill x 37..59). */
    private static final double BODY_CENTER_X = 48;
    private static final int FEET_ROW = 57;
    private static final int SHADOW_WIDTH = 44;

    private final AnchoredFigure figure = new AnchoredFigure(BODY_CENTER_X, FEET_ROW, SCALE,
            true, SHADOW_WIDTH);
    private final SpriteSheet idle = new SpriteSheet(IDLE_SHEET, FRAME_SIZE, FRAME_SIZE);
    private final SpriteSheet hurt = new SpriteSheet(HURT_SHEET, FRAME_SIZE, FRAME_SIZE);

    /**
     * Draws the slime, flinching for {@link #HURT_TICKS} ticks after a hit.
     *
     * @param graphics      where to draw
     * @param centerX       screen x of the slime's centre
     * @param feetY         screen y of the ground under it
     * @param tick          animation tick for the idle loop; 0 or more
     * @param ticksSinceHit ticks since a spell last hit it; negative if none has yet
     */
    void draw(Graphics2D graphics, double centerX, int feetY, int tick, int ticksSinceHit) {
        if (ticksSinceHit >= 0 && ticksSinceHit < HURT_TICKS) {
            figure.draw(graphics, hurt.getFrame(ticksSinceHit / HURT_TICKS_PER_FRAME), centerX,
                    feetY);
        } else {
            figure.draw(graphics, idle.getFrame(tick / SlimeSprite.TICKS_PER_FRAME), centerX,
                    feetY);
        }
    }
}
