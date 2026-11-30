package view;

import interface_adapter.game.GameState;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Draws the player's health in the top-left corner: a wooden panel with the wizard's face and a
 * wooden bar that fills red with health. Layout and art follow
 * {@code docs/ui/health-bars/README.md}; every piece is already scaled, so it is drawn 1:1.
 */
public class PlayerHealthHud {
    /** Where the whole HUD sits on screen. */
    static final int HUD_LEFT = 12;
    static final int HUD_TOP = 12;
    /** The red fill's full width; its width always snaps to this many pixels' multiples. */
    static final int FILL_FULL_WIDTH = 224;
    static final int FILL_STEP = 4;
    // Positions of each piece inside the HUD, from the spec.
    private static final int FRAME_LEFT = 80;
    private static final int FRAME_TOP = 24;
    private static final int TROUGH_LEFT = 96;
    private static final int TROUGH_TOP = 32;
    private static final int FILL_LEFT = 100;
    private static final int FILL_TOP = 36;
    private static final int FACE_LEFT = 9;
    private static final int FACE_TOP = 9;

    private final BufferedImage frame = HudImage.load("wood-bar-frame.png");
    private final BufferedImage trough = HudImage.load("wood-bar-trough.png");
    private final BufferedImage fill = HudImage.load("player-health-fill.png");
    private final BufferedImage panel = HudImage.load("wood-panel.png");
    private final BufferedImage face = HudImage.load("wizard-face.png");

    /**
     * Returns how wide the red fill is for the given health.
     *
     * @param health    current health, 0 or more
     * @param maxHealth starting health, at least 1
     * @return {@code 224 x health / maxHealth} rounded to a multiple of 4; at least 4 while
     *     health is above 0, and 0 at 0 health
     */
    static int fillWidth(int health, int maxHealth) {
        if (health <= 0) {
            return 0;
        }
        double exactWidth = (double) FILL_FULL_WIDTH * health / maxHealth;
        int steps = (int) Math.round(exactWidth / FILL_STEP);
        int width = Math.max(1, steps) * FILL_STEP;
        return Math.min(FILL_FULL_WIDTH, width);
    }

    /**
     * Draws the HUD for the given snapshot.
     *
     * @param graphics where to draw
     * @param state    the snapshot giving the player's health
     */
    public void draw(Graphics2D graphics, GameState state) {
        graphics.drawImage(frame, HUD_LEFT + FRAME_LEFT, HUD_TOP + FRAME_TOP, null);
        graphics.drawImage(trough, HUD_LEFT + TROUGH_LEFT, HUD_TOP + TROUGH_TOP, null);
        int fillWidth = fillWidth(state.getPlayerHealth(), state.getPlayerMaxHealth());
        if (fillWidth > 0) {
            // Only the left part of the fill image, as wide as the health allows.
            int left = HUD_LEFT + FILL_LEFT;
            int top = HUD_TOP + FILL_TOP;
            graphics.drawImage(fill, left, top, left + fillWidth, top + fill.getHeight(),
                    0, 0, fillWidth, fill.getHeight(), null);
        }
        graphics.drawImage(panel, HUD_LEFT, HUD_TOP, null);
        graphics.drawImage(face, HUD_LEFT + FACE_LEFT, HUD_TOP + FACE_TOP, null);
    }
}
