package view;

import interface_adapter.game.GameState;
import interface_adapter.shield.ShieldState;
import interface_adapter.shield.ShieldViewModel;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * Draws the player's shield: in front of the wizard while it is up, a white flash where an
 * attack was absorbed, and a small icon under the health bar that refills while the shield
 * recharges. It reads only its view model and the player's display state.
 */
public class ShieldLayer {
    /** The Knight Templar's shield, cut from its block animation. */
    private static final String SHIELD_SPRITE = "/sprites/effects/shield/shield.png";
    /** The white impact flash from the same animation. */
    private static final String FLASH_SPRITE = "/sprites/effects/shield/shield-flash.png";
    private static final int SHIELD_WIDTH = 7;
    private static final int SHIELD_HEIGHT = 8;
    private static final int FLASH_SIZE = 8;
    /** The recharge icon's pixel scale, the same as the wizard's. */
    private static final int SCALE = 3;
    /**
     * The shield on the wizard, and its flash, are drawn at 4 screen pixels per art pixel, a
     * third larger than the wizard, so the shield reads clearly while every pixel stays square.
     */
    private static final int WORLD_SCALE = 4;
    /** How far the shield sits from the centre of the player's box, toward its facing side. */
    private static final int FORWARD_OFFSET = 14;
    /** How far below the centre of the player's box the shield's centre sits. */
    private static final int DROP_OFFSET = 6;
    /** The recharge icon, under the health bar and right of the wizard's portrait. */
    private static final int ICON_LEFT = 112;
    private static final int ICON_TOP = 84;
    private static final float RECHARGING_ALPHA = 0.35f;
    private static final Color RECHARGE_TRACK = new Color(31, 26, 26, 160);
    private static final Color RECHARGE_FILL = new Color(239, 206, 127);
    private static final int TRACK_GAP = 4;
    private static final int TRACK_WIDTH = 4;

    private final ShieldViewModel viewModel;
    private final BufferedImage shield;
    private final BufferedImage flash;

    /**
     * Creates the layer and loads its images.
     *
     * @param viewModel the shield's display state
     * @throws IllegalStateException if an image is missing from the classpath
     */
    public ShieldLayer(ShieldViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.shield = new SpriteSheet(SHIELD_SPRITE, SHIELD_WIDTH, SHIELD_HEIGHT).getFrame(0);
        this.flash = new SpriteSheet(FLASH_SPRITE, FLASH_SIZE, FLASH_SIZE).getFrame(0);
    }

    /**
     * Draws the shield and its flash in world space, on top of the wizard. Call after the
     * wizard is drawn, with the graphics already moved to the camera.
     *
     * @param graphics world-space graphics
     * @param player   the player's display state, for its box and facing
     */
    public void paintWorld(Graphics2D graphics, GameState player) {
        ShieldState state = viewModel.getState();
        double centerX = player.getPlayerX() + player.getPlayerSize() / 2.0;
        double centerY = player.getPlayerY() + player.getPlayerSize() / 2.0 + DROP_OFFSET;
        // Hold the shield on the side the wizard faces.
        if (player.isPlayerFacingLeft()) {
            centerX -= FORWARD_OFFSET;
        } else {
            centerX += FORWARD_OFFSET;
        }
        if (state.isRaised()) {
            drawCentred(graphics, shield, centerX, centerY, player.isPlayerFacingLeft());
        }
        if (state.getFlashStrength() > 0) {
            Composite original = graphics.getComposite();
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) state.getFlashStrength()));
            drawCentred(graphics, flash, centerX, centerY, player.isPlayerFacingLeft());
            graphics.setComposite(original);
        }
    }

    /**
     * Draws the recharge icon in screen space: the shield, faded with a filling bar beside it
     * while it recharges, and solid once it is ready.
     *
     * @param graphics screen-space graphics
     */
    public void paintHud(Graphics2D graphics) {
        ShieldState state = viewModel.getState();
        int iconWidth = SHIELD_WIDTH * SCALE;
        int iconHeight = SHIELD_HEIGHT * SCALE;
        boolean recharging = state.getRechargeProgress() < 1;
        Composite original = graphics.getComposite();
        if (recharging) {
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    RECHARGING_ALPHA));
        }
        graphics.drawImage(shield, ICON_LEFT, ICON_TOP, iconWidth, iconHeight, null);
        graphics.setComposite(original);
        if (recharging) {
            // A thin bar beside the icon fills from the bottom as the shield recharges.
            int trackLeft = ICON_LEFT + iconWidth + TRACK_GAP;
            int filled = (int) Math.round(iconHeight * state.getRechargeProgress());
            graphics.setColor(RECHARGE_TRACK);
            graphics.fillRect(trackLeft, ICON_TOP, TRACK_WIDTH, iconHeight);
            graphics.setColor(RECHARGE_FILL);
            graphics.fillRect(trackLeft, ICON_TOP + iconHeight - filled, TRACK_WIDTH, filled);
        }
    }

    /**
     * Draws an image at the world scale, centred on a point, mirrored when the wizard faces
     * left.
     */
    private static void drawCentred(Graphics2D graphics, BufferedImage image, double centerX,
                                    double centerY, boolean mirrored) {
        int width = image.getWidth() * WORLD_SCALE;
        int height = image.getHeight() * WORLD_SCALE;
        int left = (int) Math.round(centerX - width / 2.0);
        int top = (int) Math.round(centerY - height / 2.0);
        if (mirrored) {
            graphics.drawImage(image, left + width, top, -width, height, null);
        } else {
            graphics.drawImage(image, left, top, width, height, null);
        }
    }
}
