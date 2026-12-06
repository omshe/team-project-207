package view;

/**
 * Draws an enemy as an animated slime fitted to its hitbox (see {@link EnemySprite} for the
 * animation and fitting rules).
 *
 * <p>The slime only fills about 28 x 17 px of each 100 x 100 frame. With the game's 56 x 34
 * hitbox (exactly 2x) every visible pixel of every idle and walk frame lies inside the hitbox;
 * the last death frame, a flat puddle, reaches two sheet pixels below it. Frames advance every
 * {@value #TICKS_PER_FRAME} ticks (7.5 frames per second). The slime attacks by touching, so
 * it has no attack animation.
 */
public class SlimeSprite extends EnemySprite {
    /** Simulation ticks each animation frame stays on screen. */
    static final int TICKS_PER_FRAME = 8;

    /**
     * Loads the slime sheets from the classpath.
     *
     * @throws IllegalStateException if a sheet is missing or has an unexpected layout
     */
    public SlimeSprite() {
        super("/sprites/enemy/slime/slime-idle.png", "/sprites/enemy/slime/slime-walk.png",
                null, "/sprites/enemy/slime/slime-hurt.png",
                "/sprites/enemy/slime/slime-death.png", TICKS_PER_FRAME);
    }
}
