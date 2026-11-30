package view;

import interface_adapter.enemy_wave.EnemyProjectileDisplayData;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Draws a mob's arrow, centred on its position and turned to point the way it flies.
 *
 * <p>The art is a 32 x 32 frame with the arrow pointing right through its middle; it is drawn at
 * {@value #SCALE}x and rotated about the frame's centre, with nearest-neighbour scaling to keep
 * the pixels sharp.
 */
public class ArrowSprite {
    private static final String SHEET = "/sprites/enemy/skeleton-archer/arrow.png";
    private static final double SCALE = 1.5;

    private final BufferedImage image;

    /**
     * Loads the arrow image from the classpath.
     *
     * @throws IllegalStateException if the image is missing or unreadable
     */
    public ArrowSprite() {
        this.image = new SpriteSheet(SHEET, 32, 32).getFrame(0);
    }

    /**
     * Draws one arrow.
     *
     * @param graphics where to draw
     * @param arrow    the arrow's centre and direction
     */
    public void draw(Graphics2D graphics, EnemyProjectileDisplayData arrow) {
        AffineTransform previous = graphics.getTransform();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.translate(arrow.getCenterX(), arrow.getCenterY());
        graphics.rotate(arrow.getAngleRadians());
        graphics.scale(SCALE, SCALE);
        graphics.drawImage(image, -image.getWidth() / 2, -image.getHeight() / 2, null);
        graphics.setTransform(previous);
    }
}
