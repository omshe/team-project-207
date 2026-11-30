package view;

import interface_adapter.game.PlayerAnimation;
import interface_adapter.main_menu.MainMenuController;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * The title screen: the SpellBound title, the idle wizard in the middle, and Play and Exit
 * buttons that call the main menu controller.
 */
public class MainMenuPanel extends JPanel {
    /** The title shown at the top of the menu. */
    public static final String TITLE = "SpellBound";
    /** Label of the button that starts a run. */
    public static final String PLAY_LABEL = "Play";
    /** Label of the button that quits the game. */
    public static final String EXIT_LABEL = "Exit";
    /** The menu's solid background colour. */
    public static final Color BACKGROUND = new Color(24, 18, 38);
    /** The title's fill colour. */
    public static final Color TITLE_COLOR = new Color(242, 201, 76);

    private static final Color TITLE_SHADOW = new Color(88, 52, 140);
    private static final Color GROUND_SHADOW = new Color(0, 0, 0, 90);
    private static final Color BUTTON_FILL = new Color(60, 42, 92);
    private static final Color BUTTON_HOVER = new Color(92, 66, 140);
    private static final Color BUTTON_PRESSED = new Color(40, 28, 62);
    private static final Color BUTTON_TEXT = new Color(240, 230, 255);

    private static final int TITLE_FONT_SIZE = 88;
    private static final int TITLE_SHADOW_OFFSET = 5;
    private static final int BUTTON_FONT_SIZE = 26;
    private static final int BUTTON_WIDTH = 220;
    private static final int BUTTON_HEIGHT = 52;
    private static final int BUTTON_GAP = 18;
    private static final int BUTTON_ARC = 14;
    private static final float BORDER_WIDTH = 2f;
    private static final float FOCUSED_BORDER_WIDTH = 4f;
    private static final int SHADOW_WIDTH = 96;
    private static final int SHADOW_HEIGHT = 18;

    // Positions as fractions of the panel height, so the layout fits any window size.
    private static final double TITLE_BASELINE = 0.27;
    private static final double WIZARD_FEET = 0.62;
    private static final double BUTTONS_TOP = 0.70;

    private static final int FRAME_MILLIS = 1000 / 60;

    private final PlayerSprite wizard;
    private final JButton playButton;
    private final JButton exitButton;
    private final Timer animation;
    private int tick;

    /**
     * Creates the menu.
     *
     * @param controller receives the Play and Exit choices; must not be null
     * @param wizard     draws the idle wizard in the middle; must have an IDLE animation
     * @param width      preferred panel width in pixels
     * @param height     preferred panel height in pixels
     */
    public MainMenuPanel(MainMenuController controller, PlayerSprite wizard,
                         int width, int height) {
        this.wizard = wizard;
        setLayout(null);
        setPreferredSize(new Dimension(width, height));
        setBackground(BACKGROUND);
        setDoubleBuffered(true);

        playButton = new MenuButton(PLAY_LABEL);
        playButton.addActionListener(event -> controller.play());
        exitButton = new MenuButton(EXIT_LABEL);
        exitButton.addActionListener(event -> controller.exit());
        add(playButton);
        add(exitButton);

        // Animates the idle wizard at the game's 60 ticks per second, only while shown.
        animation = new Timer(FRAME_MILLIS, event -> advance());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                animation.start();
            }

            @Override
            public void componentHidden(ComponentEvent event) {
                animation.stop();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (isVisible()) {
            animation.start();
        }
    }

    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    /**
     * Moves keyboard focus to the Play button, so Space starts a run as soon as the menu shows.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return playButton.requestFocusInWindow();
    }

    @Override
    public void doLayout() {
        int left = (getWidth() - BUTTON_WIDTH) / 2;
        int top = (int) Math.round(getHeight() * BUTTONS_TOP);
        playButton.setBounds(left, top, BUTTON_WIDTH, BUTTON_HEIGHT);
        exitButton.setBounds(left, top + BUTTON_HEIGHT + BUTTON_GAP, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            drawTitle(g2);
            drawWizard(g2);
        } finally {
            g2.dispose();
        }
    }

    private void advance() {
        tick++;
        repaint();
    }

    private void drawTitle(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font(Font.SERIF, Font.BOLD, TITLE_FONT_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        int x = (getWidth() - metrics.stringWidth(TITLE)) / 2;
        int baseline = (int) Math.round(getHeight() * TITLE_BASELINE);
        g2.setColor(TITLE_SHADOW);
        g2.drawString(TITLE, x + TITLE_SHADOW_OFFSET, baseline + TITLE_SHADOW_OFFSET);
        g2.setColor(TITLE_COLOR);
        g2.drawString(TITLE, x, baseline);
    }

    private void drawWizard(Graphics2D g2) {
        int centerX = getWidth() / 2;
        int feet = (int) Math.round(getHeight() * WIZARD_FEET);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(GROUND_SHADOW);
        g2.fillOval(centerX - SHADOW_WIDTH / 2, feet - SHADOW_HEIGHT / 2,
                SHADOW_WIDTH, SHADOW_HEIGHT);
        // Keep the pixel art sharp when it is scaled up.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        wizard.draw(g2, PlayerAnimation.IDLE, tick, centerX, feet, false);
    }

    /** A flat rounded button that brightens on hover and darkens while pressed. */
    private static final class MenuButton extends JButton {
        MenuButton(String label) {
            super(label);
            setFont(new Font(Font.SERIF, Font.BOLD, BUTTON_FONT_SIZE));
            setForeground(BUTTON_TEXT);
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
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, BUTTON_ARC, BUTTON_ARC);
                float border = BORDER_WIDTH;
                if (isFocusOwner()) {
                    border = FOCUSED_BORDER_WIDTH;
                }
                g2.setStroke(new BasicStroke(border));
                g2.setColor(TITLE_COLOR);
                int inset = (int) Math.ceil(border / 2);
                g2.drawRoundRect(inset, inset, getWidth() - 1 - 2 * inset,
                        getHeight() - 1 - 2 * inset, BUTTON_ARC, BUTTON_ARC);
            } finally {
                g2.dispose();
            }
            // Draws the label on top of the custom background.
            super.paintComponent(g);
        }

        private static Color fill(ButtonModel model) {
            if (model.isPressed()) {
                return BUTTON_PRESSED;
            }
            if (model.isRollover()) {
                return BUTTON_HOVER;
            }
            return BUTTON_FILL;
        }
    }
}
