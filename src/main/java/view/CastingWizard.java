package view;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * The wizard on the tutorial's spell cards, at the arena's size: one pass of a cast animation
 * from the wizard's attack sheets, then the idle animation until the next cast. Every sheet is
 * lined up on the in-game wizard's body centre and feet, so the wizard never jumps between
 * them.
 */
final class CastingWizard {
    /** Ticks each cast frame stays on screen. */
    static final int CAST_TICKS_PER_FRAME = 6;
    /** How many frames each attack sheet has. */
    static final int CAST_FRAMES = 6;
    /** How long one cast lasts: one pass through an attack sheet. */
    static final int CAST_TICKS = CAST_FRAMES * CAST_TICKS_PER_FRAME;

    private static final String IDLE_SHEET = "/sprites/wizard/Wizard-Idle.png";
    private static final int FRAME_SIZE = 100;
    private static final int IDLE_TICKS_PER_FRAME = 10;
    /** The arena's wizard scale. */
    private static final int SCALE = 3;
    /** The body's centre and the row under the feet, as in {@link PlayerSprite#wizard()}. */
    private static final double BODY_CENTER_X = 51.5;
    private static final int FEET_ROW = 60;
    private static final int SHADOW_WIDTH = 60;

    private final AnchoredFigure figure = new AnchoredFigure(BODY_CENTER_X, FEET_ROW, SCALE,
            false, SHADOW_WIDTH);
    private final SpriteSheet idle = new SpriteSheet(IDLE_SHEET, FRAME_SIZE, FRAME_SIZE);
    private final Map<Motion, SpriteSheet> casts = new EnumMap<>(Motion.class);

    /**
     * Loads the wizard's idle and attack sheets.
     *
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    CastingWizard() {
        for (Motion motion : Motion.values()) {
            casts.put(motion, new SpriteSheet(motion.sheet, FRAME_SIZE, FRAME_SIZE));
        }
    }

    /**
     * Draws the wizard facing right: casting during the first {@link #CAST_TICKS} ticks, idle
     * after that.
     *
     * @param graphics where to draw
     * @param motion   the cast animation to play
     * @param tick     ticks since the cast started; 0 or more
     * @param centerX  screen x of the wizard's body centre
     * @param feetY    screen y of the ground under the wizard's feet
     */
    void drawCasting(Graphics2D graphics, Motion motion, int tick, double centerX, int feetY) {
        if (tick < CAST_TICKS) {
            figure.draw(graphics, casts.get(motion).getFrame(tick / CAST_TICKS_PER_FRAME),
                    centerX, feetY);
        } else {
            drawIdle(graphics, tick, centerX, feetY);
        }
    }

    /**
     * Draws the wizard idling, facing right.
     *
     * @param graphics where to draw
     * @param tick     animation tick; 0 or more
     * @param centerX  screen x of the wizard's body centre
     * @param feetY    screen y of the ground under the wizard's feet
     */
    void drawIdle(Graphics2D graphics, int tick, double centerX, int feetY) {
        figure.draw(graphics, idle.getFrame(tick / IDLE_TICKS_PER_FRAME), centerX, feetY);
    }

    /**
     * Returns where a spell leaves the staff on the frame it is released.
     *
     * @param motion  the cast animation being played
     * @param centerX screen x of the wizard's body centre
     * @param feetY   screen y of the ground under the wizard's feet
     * @return the screen point of the staff's tip
     */
    Point2D staffTip(Motion motion, double centerX, int feetY) {
        return figure.toScreen(motion.tipX, motion.tipY, centerX, feetY);
    }

    /** The ways the wizard casts, each one of the wizard's attack sheets. */
    enum Motion {
        /** Swings the staff up and thrusts it forward, for spells sent straight ahead. */
        THRUST("/sprites/wizard/Wizard-Attack02.png", 4, 71, 52),
        /** Raises the staff as its head flares, for spells called down from the sky. */
        RAISE("/sprites/wizard/Wizard-Attack01.png", 3, 62, 38);

        private final String sheet;
        private final int releaseFrame;
        private final double tipX;
        private final double tipY;

        Motion(String sheet, int releaseFrame, double tipX, double tipY) {
            this.sheet = sheet;
            this.releaseFrame = releaseFrame;
            this.tipX = tipX;
            this.tipY = tipY;
        }

        /**
         * Returns when the spell leaves the staff.
         *
         * @return ticks after the cast starts; less than {@link #CAST_TICKS}
         */
        int releaseTick() {
            return releaseFrame * CAST_TICKS_PER_FRAME;
        }
    }
}
