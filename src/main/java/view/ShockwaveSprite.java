package view;

import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Draws a boss's ground shockwave as rock spikes bursting out of the ground where it is, cycling
 * through small, large and medium bursts as it travels so it reads as a wave rolling along.
 *
 * <p>The art is three 24 x 24 frames cut from the werebear's own slam (the spikes on the right
 * of its slam frames), drawn at {@value #SCALE}x and centred on the wave; it is mirrored when the
 * wave heads left, so the spikes lean the way it goes.
 */
public class ShockwaveSprite implements MissileSprite {
    private static final String SHEET = "/sprites/enemy/werebear/werebear-shockwave.png";
    private static final int FRAME_SIZE = 24;
    private static final int SCALE = 2;
    static final int TICKS_PER_FRAME = 4;

    private final SpriteSheet sheet = new SpriteSheet(SHEET, FRAME_SIZE, FRAME_SIZE);

    /**
     * Returns which frame to show after the given time in flight.
     *
     * @param ticksInFlight ticks since the wave was sent
     * @return the frame index, cycling through every frame
     */
    int frameAt(int ticksInFlight) {
        return (ticksInFlight / TICKS_PER_FRAME) % sheet.getFrameCount();
    }

    @Override
    public void draw(Graphics2D graphics, EnemyProjectileDisplayData missile) {
        BufferedImage frame = sheet.getFrame(frameAt(missile.getTicksInFlight()));
        int drawnSize = FRAME_SIZE * SCALE;
        int left = missile.getCenterX() - drawnSize / 2;
        int top = missile.getCenterY() - drawnSize / 2;
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        boolean headingLeft = Math.cos(missile.getAngleRadians()) < 0;
        if (headingLeft) {
            // Swapping the destination's left and right edges mirrors the image.
            graphics.drawImage(frame, left + drawnSize, top, left, top + drawnSize,
                    0, 0, FRAME_SIZE, FRAME_SIZE, null);
        } else {
            graphics.drawImage(frame, left, top, left + drawnSize, top + drawnSize,
                    0, 0, FRAME_SIZE, FRAME_SIZE, null);
        }
    }
}
