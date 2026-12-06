package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * Draws frames from any of one character's 100 x 100 sheets on a soft shadow, lined up on the
 * same body centre and feet row, so switching between its animations (idle, attack, hurt)
 * never makes it jump. Used by the tutorial's little scenes.
 */
final class AnchoredFigure {
    private static final int FRAME_SIZE = 100;
    private static final Color SHADOW = new Color(0, 0, 0, 110);
    private static final int SHADOW_HEIGHT = 10;

    private final double bodyCenterX;
    private final int feetRow;
    private final int scale;
    private final boolean facesLeft;
    private final int shadowWidth;

    /**
     * Describes where a character stands in its frames and how it is drawn.
     *
     * @param bodyCenterX x of the body's centre inside a frame, in sheet pixels
     * @param feetRow     y just below the feet inside a frame, in sheet pixels
     * @param scale       screen pixels per sheet pixel; at least 1
     * @param facesLeft   whether to mirror the art, which faces right, to face left
     * @param shadowWidth width of the shadow under the feet, in screen pixels
     */
    AnchoredFigure(double bodyCenterX, int feetRow, int scale, boolean facesLeft,
                   int shadowWidth) {
        this.bodyCenterX = bodyCenterX;
        this.feetRow = feetRow;
        this.scale = scale;
        this.facesLeft = facesLeft;
        this.shadowWidth = shadowWidth;
    }

    /**
     * Draws one frame with the body centred on {@code centerX} and the feet on {@code feetY}.
     *
     * @param graphics where to draw
     * @param frame    a 100 x 100 frame from one of the character's sheets
     * @param centerX  screen x of the body's centre
     * @param feetY    screen y of the ground under the feet
     */
    void draw(Graphics2D graphics, BufferedImage frame, double centerX, int feetY) {
        graphics.setColor(SHADOW);
        graphics.fillOval((int) Math.round(centerX - shadowWidth / 2.0),
                feetY - SHADOW_HEIGHT / 2, shadowWidth, SHADOW_HEIGHT);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        Point2D topLeft = toScreen(0, 0, centerX, feetY);
        int left = (int) Math.round(topLeft.getX());
        int top = (int) Math.round(topLeft.getY());
        int size = FRAME_SIZE * scale;
        if (facesLeft) {
            // The mirrored frame's left edge is at topLeft.x - size.
            graphics.drawImage(frame, left, top, left - size, top + size, 0, 0, FRAME_SIZE,
                    FRAME_SIZE, null);
        } else {
            graphics.drawImage(frame, left, top, left + size, top + size, 0, 0, FRAME_SIZE,
                    FRAME_SIZE, null);
        }
    }

    /**
     * Returns where a point of the frame lands on screen, such as the tip of a staff or a bow.
     *
     * @param sheetX  x inside the frame, in sheet pixels
     * @param sheetY  y inside the frame, in sheet pixels
     * @param centerX screen x of the body's centre, as passed to {@link #draw}
     * @param feetY   screen y of the ground under the feet, as passed to {@link #draw}
     * @return the screen point, mirrored to the other side of the body when facing left
     */
    Point2D toScreen(double sheetX, double sheetY, double centerX, int feetY) {
        double fromCenter = (sheetX - bodyCenterX) * scale;
        if (facesLeft) {
            fromCenter = -fromCenter;
        }
        return new Point2D.Double(centerX + fromCenter, feetY - (feetRow - sheetY) * scale);
    }
}
