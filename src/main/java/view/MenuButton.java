package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/**
 * The flat rounded button used by the game's menus. It brightens on hover, darkens while
 * pressed, and draws a thicker gold border while it has keyboard focus.
 */
final class MenuButton extends JButton {
    /** Gold used for menu borders and titles. */
    static final Color GOLD = new Color(242, 201, 76);
    /** Size every menu button is laid out at. */
    static final Dimension SIZE = new Dimension(220, 52);

    private static final Color FILL = new Color(60, 42, 92);
    private static final Color HOVER = new Color(92, 66, 140);
    private static final Color PRESSED = new Color(40, 28, 62);
    private static final Color TEXT = new Color(240, 230, 255);
    private static final int FONT_SIZE = 26;
    private static final int ARC = 14;
    private static final float BORDER_WIDTH = 2f;
    private static final float FOCUSED_BORDER_WIDTH = 4f;

    /**
     * Creates a button showing a label.
     *
     * @param label the text on the button
     */
    MenuButton(String label) {
        super(label);
        setFont(new Font(Font.SERIF, Font.BOLD, FONT_SIZE));
        setForeground(TEXT);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill(getModel()));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
            float border = BORDER_WIDTH;
            if (isFocusOwner()) {
                border = FOCUSED_BORDER_WIDTH;
            }
            g2.setStroke(new BasicStroke(border));
            g2.setColor(GOLD);
            int inset = (int) Math.ceil(border / 2);
            g2.drawRoundRect(inset, inset, getWidth() - 1 - 2 * inset,
                    getHeight() - 1 - 2 * inset, ARC, ARC);
        } finally {
            g2.dispose();
        }
        // Draws the label on top of the custom background.
        super.paintComponent(g);
    }

    private static Color fill(ButtonModel model) {
        if (model.isPressed()) {
            return PRESSED;
        }
        if (model.isRollover()) {
            return HOVER;
        }
        return FILL;
    }
}
