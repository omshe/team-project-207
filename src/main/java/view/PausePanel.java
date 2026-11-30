package view;

import interface_adapter.pause.PauseMenuController;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * The pause menu: dims whatever is beneath it and shows the Paused title with Resume and Quit
 * buttons. Escape also resumes. Meant to be shown as an overlay above the arena.
 */
public class PausePanel extends JPanel {
    /** The title shown above the buttons. */
    public static final String TITLE = "Paused";
    /** Label of the button that resumes the run. */
    public static final String RESUME_LABEL = "Resume";
    /** Label of the button that quits the game. */
    public static final String QUIT_LABEL = "Quit";
    /** The translucent colour laid over the arena. */
    public static final Color DIM = new Color(10, 6, 20, 170);

    private static final String RESUME_ACTION = "resume";
    private static final int TITLE_FONT_SIZE = 64;
    private static final int BUTTON_GAP = 18;
    // Positions as fractions of the panel height, so the layout fits any window size.
    private static final double TITLE_BASELINE = 0.38;
    private static final double BUTTONS_TOP = 0.46;

    private final JButton resumeButton;
    private final JButton quitButton;

    /**
     * Creates the pause menu.
     *
     * @param controller receives the Resume and Quit choices; must not be null
     */
    public PausePanel(PauseMenuController controller) {
        setLayout(null);
        // Not opaque, so the frozen arena shows through the dimming.
        setOpaque(false);

        resumeButton = new MenuButton(RESUME_LABEL);
        resumeButton.addActionListener(event -> controller.resume());
        quitButton = new MenuButton(QUIT_LABEL);
        quitButton.addActionListener(event -> controller.quit());
        add(resumeButton);
        add(quitButton);

        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), RESUME_ACTION);
        getActionMap().put(RESUME_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                controller.resume();
            }
        });
        // Swallows clicks so they never reach the arena underneath (no casting while paused).
        addMouseListener(new MouseAdapter() {});
    }

    /**
     * Moves keyboard focus to the Resume button, so Space or Escape resumes straight away.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return resumeButton.requestFocusInWindow();
    }

    @Override
    public void doLayout() {
        int width = MenuButton.SIZE.width;
        int height = MenuButton.SIZE.height;
        int left = (getWidth() - width) / 2;
        int top = (int) Math.round(getHeight() * BUTTONS_TOP);
        resumeButton.setBounds(left, top, width, height);
        quitButton.setBounds(left, top + height + BUTTON_GAP, width, height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(DIM);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font(Font.SERIF, Font.BOLD, TITLE_FONT_SIZE));
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(MenuButton.GOLD);
            g2.drawString(TITLE, (getWidth() - metrics.stringWidth(TITLE)) / 2,
                    (int) Math.round(getHeight() * TITLE_BASELINE));
        } finally {
            g2.dispose();
        }
    }
}
