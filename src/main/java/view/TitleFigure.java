package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * One character standing in the title scene, playing an idle animation from its sprite sheet
 * on a soft shadow, scaled up and optionally turned to face left.
 */
final class TitleFigure {
    private static final int FRAME_SIZE = 100;
    private static final Color SHADOW = new Color(0, 0, 0, 110);
    private static final double SHADOW_WIDTH_SHARE = 0.9;
    private static final int SHADOW_HEIGHT = 12;

    private final SpriteSheet sheet;
    private final int ticksPerFrame;
    private final int scale;
    private final boolean facesLeft;
    private final Rectangle visible;

    /**
     * Loads a figure's idle sheet.
     *
     * @param sheetPath     classpath path of a one-row sheet of 100 x 100 frames
     * @param ticksPerFrame ticks each frame stays on screen; at least 1
     * @param scale         screen pixels per sheet pixel; at least 1
     * @param facesLeft     whether to mirror the art, which faces right, to face left
     * @throws IllegalStateException if the sheet is missing or has an unexpected layout
     */
    TitleFigure(String sheetPath, int ticksPerFrame, int scale, boolean facesLeft) {
        this.sheet = new SpriteSheet(sheetPath, FRAME_SIZE, FRAME_SIZE);
        this.ticksPerFrame = ticksPerFrame;
        this.scale = scale;
        this.facesLeft = facesLeft;
        this.visible = sheet.getVisibleBounds();
    }

    /**
     * Draws the figure with its feet centred on a point.
     *
     * @param graphics where to draw
     * @param centerX  x the figure's body is centred on
     * @param feetY    y of the ground under its feet
     * @param tick     animation tick
     */
    void draw(Graphics2D graphics, int centerX, int feetY, int tick) {
        int shadowWidth = (int) Math.round(visible.width * scale * SHADOW_WIDTH_SHARE);
        graphics.setColor(SHADOW);
        graphics.fillOval(centerX - shadowWidth / 2, feetY - SHADOW_HEIGHT / 2, shadowWidth,
                SHADOW_HEIGHT);

        BufferedImage frame = sheet.getFrame(tick / ticksPerFrame);
        double bodyCenter = visible.getCenterX();
        if (facesLeft) {
            bodyCenter = FRAME_SIZE - bodyCenter;
        }
        int left = (int) Math.round(centerX - bodyCenter * scale);
        int top = feetY - (visible.y + visible.height) * scale;
        int size = FRAME_SIZE * scale;
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (facesLeft) {
            graphics.drawImage(frame, left + size, top, left, top + size, 0, 0, FRAME_SIZE,
                    FRAME_SIZE, null);
        } else {
            graphics.drawImage(frame, left, top, size, size, null);
        }
    }
}
