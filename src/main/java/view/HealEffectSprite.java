package view;

import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.game.GameState;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Plays the priest's heal effect (green crosses rising from a ring) on the player once, right
 * after a wave-clear heal, so the reward shows on the wizard as well as on the health bar.
 *
 * <p>The effect's frames are drawn on the same 100 x 100 grid as the wizard's, so it is lined
 * up the same way: centred on the player's box with its ring around the player's feet, at the
 * wizard's scale. It is drawn over the wizard.
 */
public class HealEffectSprite {
    /** How long each of the four frames stays on screen: the whole effect lasts 0.6 s. */
    static final int TICKS_PER_FRAME = 9;
    static final int FRAME_COUNT = 4;
    static final int DURATION_TICKS = TICKS_PER_FRAME * FRAME_COUNT;
    private static final String SHEET = "/sprites/effects/priest-heal-effect.png";
    private static final int FRAME_SIZE = 100;
    private static final int SCALE = 3;
    /** Centre of the effect inside a frame, in sheet pixels (it fills x 36..66). */
    private static final double EFFECT_CENTER_X = 51;
    /** The sheet row that sits on the player's feet, as for the wizard. */
    private static final int FEET_Y = 60;

    private final SpriteAnimation animation =
            new SpriteAnimation(SHEET, FRAME_SIZE, TICKS_PER_FRAME);

    /**
     * Returns whether the effect is playing.
     *
     * @param wave the latest wave snapshot, which records the latest heal
     * @return {@code true} from the tick of a heal until {@link #DURATION_TICKS} ticks later;
     *     {@code false} before the first heal
     */
    static boolean isPlaying(EnemyWaveState wave) {
        return !wave.getHealText().isEmpty() && wave.getTicksSinceHeal() < DURATION_TICKS;
    }

    /**
     * Draws the current frame on the player if a heal has just happened; otherwise draws
     * nothing. Call it with world coordinates, after drawing the player.
     *
     * @param world  where to draw, already moved to world coordinates
     * @param player the snapshot giving the player's box
     * @param wave   the snapshot giving how long ago the latest heal was
     */
    public void draw(Graphics2D world, GameState player, EnemyWaveState wave) {
        if (!isPlaying(wave)) {
            return;
        }
        double boxCenterX = player.getPlayerX() + player.getPlayerSize() / 2.0;
        int feetBottom = player.getPlayerY() + player.getPlayerSize();
        drawAt(world, boxCenterX, feetBottom, SCALE, (int) wave.getTicksSinceHeal());
    }

    /**
     * Draws one frame of the effect lined up with a wizard drawn at a given scale: centred on
     * the wizard's body with its ring around their feet. The frames loop, so a tick that keeps
     * counting plays the effect over and over, as on the title screen.
     *
     * @param graphics where to draw
     * @param centerX  x of the wizard's body centre
     * @param feetY    y of the ground under the wizard's feet
     * @param scale    screen pixels per sheet pixel, the same as the wizard's; at least 1
     * @param tick     ticks since the effect started; 0 or more
     */
    public void drawAt(Graphics2D graphics, double centerX, int feetY, int scale, int tick) {
        BufferedImage frame = animation.frameAt(tick);
        int left = (int) Math.round(centerX - EFFECT_CENTER_X * scale);
        int top = feetY - FEET_Y * scale;
        int size = FRAME_SIZE * scale;
        graphics.drawImage(frame, left, top, left + size, top + size,
                0, 0, FRAME_SIZE, FRAME_SIZE, null);
    }
}
