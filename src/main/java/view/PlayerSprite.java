package view;

import interface_adapter.game.GameState;
import interface_adapter.game.PlayerAnimation;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

/**
 * Draws the player's current animation frame, scaled up, flipped when facing left,
 * with the character's feet on the bottom edge of the player's box.
 */
public class PlayerSprite {
    private static final int WIZARD_SCALE = 3;

    private final Map<PlayerAnimation, SpriteAnimation> animations;
    private final int frameSize;
    private final int scale;
    private final double bodyCenterX;
    private final int feetY;

    /**
     * Creates a sprite from one animation per PlayerAnimation.
     *
     * @param animations  the animation to play for each PlayerAnimation
     * @param frameSize   width and height of one sheet frame, in sheet pixels
     * @param scale       how many screen pixels each sheet pixel becomes
     * @param bodyCenterX x of the character's body centre inside a frame, in sheet pixels
     * @param feetY       y just below the character's feet inside a frame, in sheet pixels
     */
    public PlayerSprite(Map<PlayerAnimation, SpriteAnimation> animations,
                        int frameSize, int scale, double bodyCenterX, int feetY) {
        this.animations = new EnumMap<>(animations);
        this.frameSize = frameSize;
        this.scale = scale;
        this.bodyCenterX = bodyCenterX;
        this.feetY = feetY;
    }

    /**
     * The wizard from the Tiny RPG Character Asset Pack (100x100 frames, body spans x 43..59,
     * feet on row 59), drawn at the game's 3x scale.
     *
     * @return the in-game wizard sprite
     */
    public static PlayerSprite wizard() {
        return wizard(WIZARD_SCALE);
    }

    /**
     * The same wizard as {@link #wizard()}, drawn at another whole-number scale (for example
     * larger on the main menu).
     *
     * @param scale how many screen pixels each sheet pixel becomes; must be at least 1
     * @return a wizard sprite at that scale
     */
    public static PlayerSprite wizard(int scale) {
        Map<PlayerAnimation, SpriteAnimation> animations = new EnumMap<>(PlayerAnimation.class);
        animations.put(PlayerAnimation.IDLE,
                new SpriteAnimation("/sprites/wizard/Wizard-Idle.png", 100, 10));
        animations.put(PlayerAnimation.WALK,
                new SpriteAnimation("/sprites/wizard/Wizard-Walk.png", 100, 6));
        return new PlayerSprite(animations, 100, scale, 51.5, 60);
    }

    /**
     * Draws the player's current frame, centred on the player box with its feet on the box's
     * bottom edge.
     *
     * @param g2    where to draw
     * @param state the snapshot giving the player's box, animation, tick and facing
     */
    public void draw(Graphics2D g2, GameState state) {
        double boxCenterX = state.getPlayerX() + state.getPlayerSize() / 2.0;
        int boxBottom = state.getPlayerY() + state.getPlayerSize();
        draw(g2, state.getPlayerAnimation(), state.getPlayerAnimationTick(), boxCenterX,
                boxBottom, state.isPlayerFacingLeft());
    }

    /**
     * Draws one frame of an animation with the character's body centred on {@code centerX} and
     * its feet on {@code feetBottom}.
     *
     * @param g2         where to draw
     * @param animation  which animation to play; must have been supplied to this sprite
     * @param tick       how many ticks the animation has played for; it loops
     * @param centerX    screen x for the centre of the character's body
     * @param feetBottom screen y the character's feet stand on
     * @param facingLeft whether to mirror the frame so the character faces left
     */
    public void draw(Graphics2D g2, PlayerAnimation animation, int tick, double centerX,
                     int feetBottom, boolean facingLeft) {
        BufferedImage frame = animations.get(animation).frameAt(tick);
        int size = frameSize * scale;
        int top = feetBottom - feetY * scale;

        if (facingLeft) {
            // Mirror the frame by drawing it with its left and right edges swapped.
            int left = (int) Math.round(centerX - (frameSize - bodyCenterX) * scale);
            g2.drawImage(frame, left + size, top, left, top + size,
                    0, 0, frameSize, frameSize, null);
        } else {
            int left = (int) Math.round(centerX - bodyCenterX * scale);
            g2.drawImage(frame, left, top, left + size, top + size,
                    0, 0, frameSize, frameSize, null);
        }
    }
}
