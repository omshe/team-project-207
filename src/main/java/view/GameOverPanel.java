package view;

import interface_adapter.game_over.GameOverController;
import interface_adapter.game_over.RunCardState;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.Executor;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * The death screen: dims the frozen arena and shows "You died", the run's results, and the Save
 * Run Card and Quit buttons. Below them a status line reports the card's progress, and once a
 * card is saved its preview appears beside the results. Meant to be shown as an overlay above
 * the arena.
 *
 * <p>Save Run Card asks for a destination first; cancelling stops there. Otherwise it takes the
 * background picture (once, so every retry uses the same one) and saves the card on a
 * background thread, keeping the button disabled until that finishes.
 */
public class GameOverPanel extends JPanel {
    /** The title shown at the top. */
    public static final String TITLE = "You died";
    /** Label of the button that saves the run card. */
    public static final String SAVE_LABEL = "Save Run Card";
    /** Label of the button that quits the game. */
    public static final String QUIT_LABEL = "Quit";
    /** Labels of the result rows, top to bottom. */
    static final String[] RESULT_LABELS = {
        "Score", "Enemies defeated", "Time survived", "Waves cleared",
    };

    private static final Color TITLE_COLOR = new Color(238, 64, 73);
    private static final Color TEXT = new Color(240, 230, 255);
    private static final Color ERROR_TEXT = new Color(255, 140, 140);
    private static final int TITLE_FONT_SIZE = 64;
    private static final int RESULT_FONT_SIZE = 26;
    private static final int STATUS_FONT_SIZE = 18;
    private static final int RESULTS_WIDTH = 340;
    private static final int RESULT_ROW_HEIGHT = 36;
    private static final int BUTTON_WIDTH = 260;
    private static final int BUTTON_GAP = 18;
    private static final int STATUS_GAP = 16;
    private static final int STATUS_HEIGHT = 64;
    private static final int STATUS_MAX_WIDTH = 520;
    private static final int PREVIEW_WIDTH = 400;
    private static final int PREVIEW_HEIGHT = 210;
    private static final float PREVIEW_BORDER = 2f;
    private static final int SIDE_MARGIN = 24;
    // Positions as fractions of the panel, so the layout fits any window size.
    private static final double TITLE_BASELINE = 0.19;
    private static final double RESULTS_TOP = 0.26;
    private static final double BUTTONS_TOP = 0.54;
    private static final double CENTERED = 0.5;
    private static final double LEFT_COLUMN = 0.29;
    private static final double RIGHT_COLUMN = 0.73;
    private static final double PREVIEW_MIDDLE = 0.45;

    private final GameOverController controller;
    private final RunResultsViewModel results;
    private final RunCardViewModel card;
    private final RunCardDestinationChooser chooser;
    private final RunCardBackground background;
    private final Executor worker;
    private final JButton saveButton;
    private final JButton quitButton;
    private final JLabel status;
    private byte[] backgroundJpeg;
    private boolean saving;
    private BufferedImage preview;

    /**
     * Creates the death screen.
     *
     * @param controller receives the Save Run Card and Quit choices; must not be null
     * @param results    the finished run's results to show; must not be null
     * @param card       the progress of saving the run card; must not be null
     * @param chooser    asks the player where to save the card; must not be null
     * @param background supplies the card's background picture; must not be null
     * @param worker     runs each save away from Swing's thread; must not be null
     */
    public GameOverPanel(GameOverController controller, RunResultsViewModel results,
                         RunCardViewModel card, RunCardDestinationChooser chooser,
                         RunCardBackground background, Executor worker) {
        this.controller = controller;
        this.results = results;
        this.card = card;
        this.chooser = chooser;
        this.background = background;
        this.worker = worker;
        setLayout(null);
        // Not opaque, so the frozen arena shows through the dimming.
        setOpaque(false);

        saveButton = new MenuButton(SAVE_LABEL);
        saveButton.addActionListener(event -> saveRunCard());
        quitButton = new MenuButton(QUIT_LABEL);
        quitButton.addActionListener(event -> controller.quit());
        status = new JLabel("", SwingConstants.CENTER);
        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, STATUS_FONT_SIZE));
        status.setVerticalAlignment(SwingConstants.TOP);
        add(saveButton);
        add(quitButton);
        add(status);

        results.addPropertyChangeListener(event -> onSwingThread(() -> repaint()));
        card.addPropertyChangeListener(event -> onSwingThread(() -> showCardState()));
        // Swallows clicks so they never reach the arena underneath (no casting after death).
        addMouseListener(new MouseAdapter() {});
    }

    /**
     * Moves keyboard focus to the Save Run Card button.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return saveButton.requestFocusInWindow();
    }

    /**
     * Returns whether Save Run Card can be clicked right now.
     *
     * @return {@code false} while a card is being generated or saved
     */
    boolean isSaveEnabled() {
        return saveButton.isEnabled();
    }

    /**
     * Returns the status line as shown, without any formatting markup.
     *
     * @return the current status text; empty for none
     */
    String getStatusText() {
        return card.getState().getMessage();
    }

    /**
     * Returns whether a saved card's preview is showing.
     *
     * @return {@code true} once a card has been saved and its image could be read
     */
    boolean isPreviewShowing() {
        return preview != null;
    }

    /** Clicks Save Run Card, as the player would. */
    void clickSave() {
        saveButton.doClick();
    }

    /** Clicks Quit, as the player would. */
    void clickQuit() {
        quitButton.doClick();
    }

    @Override
    public void doLayout() {
        int center = columnCenter();
        int buttonHeight = MenuButton.SIZE.height;
        int buttonLeft = center - BUTTON_WIDTH / 2;
        int top = (int) Math.round(getHeight() * BUTTONS_TOP);
        saveButton.setBounds(buttonLeft, top, BUTTON_WIDTH, buttonHeight);
        quitButton.setBounds(buttonLeft, top + buttonHeight + BUTTON_GAP, BUTTON_WIDTH,
                buttonHeight);

        int statusWidth = Math.min(STATUS_MAX_WIDTH, 2 * (center - SIDE_MARGIN));
        int statusTop = top + 2 * buttonHeight + BUTTON_GAP + STATUS_GAP;
        status.setBounds(center - statusWidth / 2, statusTop, statusWidth, STATUS_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(PausePanel.DIM);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int center = columnCenter();
            paintTitle(g2, center);
            paintResults(g2, center);
            paintPreview(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintTitle(Graphics2D g2, int center) {
        g2.setFont(new Font(Font.SERIF, Font.BOLD, TITLE_FONT_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(TITLE_COLOR);
        g2.drawString(TITLE, center - metrics.stringWidth(TITLE) / 2,
                (int) Math.round(getHeight() * TITLE_BASELINE));
    }

    private void paintResults(Graphics2D g2, int center) {
        RunResultsState state = results.getState();
        String[] values = {
            state.getScore(), state.getEnemiesDefeated(), state.getTimeSurvived(),
            state.getWavesCleared(),
        };
        g2.setFont(new Font(Font.SERIF, Font.BOLD, RESULT_FONT_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        int left = center - RESULTS_WIDTH / 2;
        int right = center + RESULTS_WIDTH / 2;
        int baseline = (int) Math.round(getHeight() * RESULTS_TOP) + metrics.getAscent();
        for (int row = 0; row < RESULT_LABELS.length; row++) {
            int y = baseline + row * RESULT_ROW_HEIGHT;
            g2.setColor(TEXT);
            g2.drawString(RESULT_LABELS[row], left, y);
            g2.setColor(MenuButton.GOLD);
            g2.drawString(values[row], right - metrics.stringWidth(values[row]), y);
        }
    }

    private void paintPreview(Graphics2D g2) {
        if (preview == null) {
            return;
        }
        int left = (int) Math.round(getWidth() * RIGHT_COLUMN) - PREVIEW_WIDTH / 2;
        int top = (int) Math.round(getHeight() * PREVIEW_MIDDLE) - PREVIEW_HEIGHT / 2;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(preview, left, top, PREVIEW_WIDTH, PREVIEW_HEIGHT, null);
        g2.setColor(MenuButton.GOLD);
        g2.setStroke(new BasicStroke(PREVIEW_BORDER));
        g2.drawRect(left, top, PREVIEW_WIDTH, PREVIEW_HEIGHT);
    }

    /** The middle of the column holding the title, results and buttons. */
    private int columnCenter() {
        double column = CENTERED;
        if (preview != null) {
            column = LEFT_COLUMN;
        }
        return (int) Math.round(getWidth() * column);
    }

    private void saveRunCard() {
        if (saving) {
            return;
        }
        String destination = chooser.chooseDestination(this);
        if (destination == null) {
            return;
        }
        if (backgroundJpeg == null) {
            backgroundJpeg = background.captureJpeg();
        }
        byte[] picture = backgroundJpeg;
        saving = true;
        updateSaveButton();
        worker.execute(() -> {
            try {
                controller.saveRunCard(destination, picture);
            } finally {
                SwingUtilities.invokeLater(() -> {
                    saving = false;
                    updateSaveButton();
                });
            }
        });
    }

    private void showCardState() {
        RunCardState state = card.getState();
        status.setForeground(TEXT);
        if (state.isError()) {
            status.setForeground(ERROR_TEXT);
        }
        status.setText(wrapped(state.getMessage()));
        preview = decode(state.getPreviewPng());
        updateSaveButton();
        revalidate();
        doLayout();
        repaint();
    }

    private void updateSaveButton() {
        saveButton.setEnabled(!saving && !card.getState().isBusy());
    }

    private static BufferedImage decode(byte[] png) {
        if (png == null) {
            return null;
        }
        try {
            return ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException error) {
            return null;
        }
    }

    /** Lets a label wrap long text, such as a file path, over several centred lines. */
    private static String wrapped(String text) {
        if (text.isEmpty()) {
            return "";
        }
        String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><div style='text-align:center'>" + escaped + "</div></html>";
    }

    private static void onSwingThread(Runnable work) {
        if (SwingUtilities.isEventDispatchThread()) {
            work.run();
        } else {
            SwingUtilities.invokeLater(work);
        }
    }
}
