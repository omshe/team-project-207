package interface_adapter.camera;

import interface_adapter.game.GameState;
import java.util.Objects;

/** An immutable view of world coordinates centred on the wizard for one displayed frame. */
public final class CameraViewport {
    private static final double HALF = 0.5;

    private final double originX;
    private final double originY;
    private final int width;
    private final int height;

    private CameraViewport(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Viewport dimensions must be positive.");
        }
        this.width = width;
        this.height = height;
        originX = 0;
        originY = 0;
    }

    /**
     * Centres the viewport on the displayed player box, including when it is near a map edge.
     * The origin is the world position displayed at the top-left of the viewport.
     *
     * @param player player display state for the frame, with a positive box size
     * @param width viewport width in logical pixels
     * @param height viewport height in logical pixels
     * @throws NullPointerException if player is null
     * @throws IllegalArgumentException if the box size, width or height is not positive
     */
    public CameraViewport(GameState player, int width, int height) {
        Objects.requireNonNull(player, "Player display state is required.");
        if (player.getPlayerSize() <= 0 || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Player and viewport dimensions must be positive.");
        }
        this.width = width;
        this.height = height;
        double halfPlayer = player.getPlayerSize() * HALF;
        originX = player.getPlayerX() + halfPlayer - width * HALF;
        originY = player.getPlayerY() + halfPlayer - height * HALF;
    }

    /**
     * Describes a fixed view with world (0, 0) at the top-left.
     *
     * @param width viewport width in logical pixels
     * @param height viewport height in logical pixels
     * @return the fixed viewport for this frame
     * @throws IllegalArgumentException if either dimension is not positive
     */
    public static CameraViewport fixed(int width, int height) {
        return new CameraViewport(width, height);
    }

    /**
     * Returns the world x at the left edge.
     *
     * @return the horizontal origin, which may be negative or fractional
     */
    public double getOriginX() {
        return originX;
    }

    /**
     * Returns the world y at the top edge.
     *
     * @return the vertical origin, which may be negative or fractional
     */
    public double getOriginY() {
        return originY;
    }

    /**
     * Returns the horizontal extent of the view.
     *
     * @return the width in logical pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the vertical extent of the view.
     *
     * @return the height in logical pixels
     */
    public int getHeight() {
        return height;
    }

    /**
     * Locates a world x relative to the viewport's left edge.
     *
     * @param worldX horizontal world position
     * @return horizontal screen position in logical pixels, including offscreen positions
     */
    public double toScreenX(double worldX) {
        return worldX - originX;
    }

    /**
     * Locates a world y relative to the viewport's top edge.
     *
     * @param worldY vertical world position
     * @return vertical screen position in logical pixels, including offscreen positions
     */
    public double toScreenY(double worldY) {
        return worldY - originY;
    }

    /**
     * Resolves a horizontal screen position to the corresponding world position.
     *
     * @param screenX logical pixels from the left edge
     * @return the world x shown there in this frame
     */
    public double toWorldX(double screenX) {
        return originX + screenX;
    }

    /**
     * Resolves a vertical screen position to the corresponding world position.
     *
     * @param screenY logical pixels from the top edge
     * @return the world y shown there in this frame
     */
    public double toWorldY(double screenY) {
        return originY + screenY;
    }
}
