package view;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * The fireball that points at the highlighted menu choice, flickering through its flight
 * frames and bobbing towards the words. One cursor is shared by every choice on a screen, and
 * the screen moves it on by one tick per frame.
 */
final class MenuCursor {
    private static final String SHEET = "/sprites/spells/fireball/fireball.png";
    private static final int FRAME_SIZE = 100;
    private static final int FLIGHT_FRAMES = 4;
    private static final int TICKS_PER_FRAME = 5;
    private static final int SCALE = 3;
    private static final double BOB_RATE = 0.12;
    private static final double BOB_REACH = 3;

    private final SpriteSheet sheet = new SpriteSheet(SHEET, FRAME_SIZE, FRAME_SIZE);
    private final Rectangle flight = flightBounds(sheet);
    private int tick;

    /** Moves the animation on by one tick. */
    void advance() {
        tick++;
    }

    /**
     * Returns how much room the cursor needs beside a choice.
     *
     * @return the drawn width in pixels
     */
    int width() {
        return flight.width * SCALE;
    }

    /**
     * Draws the fireball pointing right, its nose near a point.
     *
     * @param graphics where to draw
     * @param noseX    x the front of the fireball reaches
     * @param centerY  y the fireball is centred on
     */
    void draw(Graphics2D graphics, int noseX, int centerY) {
        BufferedImage frame = sheet.getFrame((tick / TICKS_PER_FRAME) % FLIGHT_FRAMES);
        int bob = (int) Math.round(BOB_REACH * Math.sin(tick * BOB_RATE));
        int left = noseX - (flight.x + flight.width) * SCALE + bob;
        int top = (int) Math.round(centerY - flight.getCenterY() * SCALE);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(frame, left, top, FRAME_SIZE * SCALE, FRAME_SIZE * SCALE, null);
    }

    /** The area the flight frames draw in; the sheet's later impact frames are larger. */
    private static Rectangle flightBounds(SpriteSheet sheet) {
        Rectangle bounds = null;
        for (int index = 0; index < FLIGHT_FRAMES; index++) {
            BufferedImage frame = sheet.getFrame(index);
            for (int y = 0; y < frame.getHeight(); y++) {
                for (int x = 0; x < frame.getWidth(); x++) {
                    if ((frame.getRGB(x, y) >>> 24) == 0) {
                        continue;
                    }
                    Rectangle pixel = new Rectangle(x, y, 1, 1);
                    if (bounds == null) {
                        bounds = pixel;
                    } else {
                        bounds.add(pixel);
                    }
                }
            }
        }
        if (bounds == null) {
            throw new IllegalStateException("The fireball's flight frames are empty: " + SHEET);
        }
        return bounds;
    }
}
