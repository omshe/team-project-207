package view;

import interface_adapter.game_over.GameOverController;
import interface_adapter.game_over.RetryRunState;
import interface_adapter.game_over.RetryRunViewModel;
import interface_adapter.game_over.RunCardState;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * The death screen. Over a moment the frozen arena fades into the dungeon hall of the title
 * screen after the fight (see {@link GameOverScene}): the wizard falls, "You Died" drops into
 * place, the run's results land one by one on a stone tablet, and then the Retry, Save Run Card
 * and Quit choices appear with the fireball cursor. Clicking or pressing Enter skips straight
 * to the choices. A status line under the choices reports a run card being saved or a retry
 * that failed, and once a card is saved it takes the results' place on the tablet.
 *
 * <p>Save Run Card asks for a destination first; cancelling stops there. Otherwise it takes the
 * background picture (once, so every retry uses the same one) and saves the card on a
 * background thread. Save and Retry wait while a card is being saved, so its outcome is always
 * seen, and every choice waits while a fresh run is being prepared.
 *
 * <p>Meant to be shown as an overlay above the run's arena; the scene is centred, at the game's
 * 960 x 640 view, if the panel is larger.
 */
public class GameOverPanel extends JPanel {
    /** The title shown at the top. */
    public static final String TITLE = GameOverScene.TITLE;
    /** Label of the choice that starts a fresh run. */
    public static final String RETRY_LABEL = "Retry";
    /** Label of the choice that saves the run card. */
    public static final String SAVE_LABEL = "Save Run Card";
    /** Label of the choice that quits the game. */
    public static final String QUIT_LABEL = "Quit";
    /** Colour around the scene when the panel is larger than it. */
    public static final Color BACKGROUND = Color.BLACK;

    /** Ticks the arena takes to fade into the scene. */
    static final int FADE_TICKS = 36;
    /** The tick the results tablet starts to rise. */
    static final int TABLET_TICK = 74;
    /** The tick the choices appear, once the score has landed. */
    static final int CHOICES_TICK = TABLET_TICK + ResultsTablet.revealTicks() + 4;

    private static final int WIDTH = GameOverScene.WIDTH;
    private static final int HEIGHT = GameOverScene.HEIGHT;
    private static final int TABLET_TOP = 234;
    private static final float CHOICE_SIZE = GameFonts.TEXT_GRID * 3;
    private static final int CHOICES_TOP = 426;
    private static final int CHOICE_GAP = 2;
    private static final float STATUS_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int STATUS_BASELINE = 570;
    private static final int STATUS_WIDTH = 600;
    private static final int STATUS_LINE_GAP = 4;
    private static final int STATUS_OUTLINE_WIDTH = 2;
    private static final Color STATUS = new Color(222, 212, 244);
    private static final Color STATUS_WARNING = new Color(255, 146, 140);
    private static final Color STATUS_OUTLINE = new Color(16, 8, 26);
    private static final int FRAME_MILLIS = 1000 / 60;
    private static final String SKIP = "skipIntro";

    private final GameOverScene scene;
    private final GameOverController controller;
    private final RunResultsViewModel results;
    private final RunCardViewModel card;
    private final RetryRunViewModel retry;
    private final RunCardDestinationChooser chooser;
    private final RunCardBackground background;
    private final Executor worker;
    private final MenuCursor cursor = new MenuCursor();
    private final MenuSelection selection = new MenuSelection(this);
    private final ResultsTablet tablet = new ResultsTablet();
    private final List<TitleMenuItem> choices = new ArrayList<>();
    private final TitleMenuItem retryChoice;
    private final TitleMenuItem saveChoice;
    private final TitleMenuItem quitChoice;
    private final Font statusFont = GameFonts.text(STATUS_SIZE);
    private final Timer animation;
    private final PropertyChangeListener retryListener =
            event -> onSwingThread(() -> showRetryState());
    private BufferedImage fadeBuffer;
    private byte[] backgroundJpeg;
    private boolean saving;
    private BufferedImage preview;
    private String status = "";
    private boolean statusWarning;
    private boolean revealed;
    private int tick;

    /**
     * Creates the death screen, waiting for its opening until it is first shown.
     *
     * @param scene      paints the hall, the fallen wizard and the lettering; may be shared
     * @param controller receives the Retry, Save Run Card and Quit choices; must not be null
     * @param results    the finished run's results to show; must not be null
     * @param card       the progress of saving the run card; must not be null
     * @param retry      the progress of a retry, shared by every run's death screen; this
     *                   screen follows it until {@link #release()}
     * @param chooser    asks the player where to save the card; must not be null
     * @param background supplies the card's background picture; must not be null
     * @param worker     runs each save away from Swing's thread; must not be null
     */
    public GameOverPanel(GameOverScene scene, GameOverController controller,
                         RunResultsViewModel results, RunCardViewModel card,
                         RetryRunViewModel retry, RunCardDestinationChooser chooser,
                         RunCardBackground background, Executor worker) {
        this.scene = scene;
        this.controller = controller;
        this.results = results;
        this.card = card;
        this.retry = retry;
        this.chooser = chooser;
        this.background = background;
        this.worker = worker;
        setLayout(null);
        // Not opaque while fading in, so the frozen arena shows through.
        setOpaque(false);
        setFocusable(true);

        retryChoice = addChoice(RETRY_LABEL, () -> controller.retry());
        saveChoice = addChoice(SAVE_LABEL, () -> saveRunCard());
        quitChoice = addChoice(QUIT_LABEL, () -> controller.quit());
        setChoicesVisible(false);

        results.addPropertyChangeListener(event -> onSwingThread(() -> repaint()));
        card.addPropertyChangeListener(event -> onSwingThread(() -> showCardState()));
        retry.addPropertyChangeListener(retryListener);
        showRetryState();
        // Takes every click, so none reaches the arena underneath (no casting after death);
        // a click during the opening skips it.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                skipIntro();
            }
        });
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), SKIP);
        getActionMap().put(SKIP, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                skipIntro();
            }
        });

        animation = new Timer(FRAME_MILLIS, event -> advance());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                startIntro();
            }

            @Override
            public void componentHidden(ComponentEvent event) {
                animation.stop();
            }
        });
    }

    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    /**
     * Stops this screen for good: its animation stops and it no longer follows the shared
     * retry state, so a retired run's screen can be let go. Call it once the run it belongs
     * to is closed.
     */
    public void release() {
        animation.stop();
        retry.removePropertyChangeListener(retryListener);
    }

    /**
     * Moves keyboard focus to the highlighted choice (Retry at first), or to the screen itself
     * while the choices have yet to appear, so Enter can skip the opening.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        if (revealed && selection.focusHighlighted()) {
            return true;
        }
        return super.requestFocusInWindow();
    }

    /** Skips the rest of the opening: the results and the choices show at once. */
    void skipIntro() {
        if (revealed) {
            return;
        }
        tick = Math.max(tick, CHOICES_TICK);
        reveal();
    }

    /**
     * Returns whether the choices have appeared.
     *
     * @return {@code true} once the opening has finished or been skipped
     */
    boolean areChoicesShowing() {
        return revealed;
    }

    /**
     * Returns whether Retry can be picked right now.
     *
     * @return {@code false} while a card is being saved or a fresh run is being prepared
     */
    boolean isRetryEnabled() {
        return retryChoice.isEnabled();
    }

    /**
     * Returns whether Save Run Card can be picked right now.
     *
     * @return {@code false} while a card is being generated or saved, or a fresh run prepared
     */
    boolean isSaveEnabled() {
        return saveChoice.isEnabled();
    }

    /**
     * Returns whether Quit can be picked right now.
     *
     * @return {@code false} while a fresh run is being prepared
     */
    boolean isQuitEnabled() {
        return quitChoice.isEnabled();
    }

    /**
     * Returns the status line as shown.
     *
     * @return the latest news of the run card or a retry; empty for none
     */
    String getStatusText() {
        return status;
    }

    /**
     * Returns whether the status line reports a problem.
     *
     * @return {@code true} if it is drawn as a warning
     */
    boolean isStatusWarning() {
        return statusWarning;
    }

    /**
     * Returns whether a saved card's preview is showing.
     *
     * @return {@code true} once a card has been saved and its image could be read
     */
    boolean isPreviewShowing() {
        return preview != null;
    }

    /** Picks Retry, as the player would. */
    void clickRetry() {
        retryChoice.doClick(0);
    }

    /** Picks Save Run Card, as the player would. */
    void clickSave() {
        saveChoice.doClick(0);
    }

    /** Picks Quit, as the player would. */
    void clickQuit() {
        quitChoice.doClick(0);
    }

    @Override
    public void doLayout() {
        int left = originX();
        int top = originY() + CHOICES_TOP;
        for (TitleMenuItem choice : choices) {
            Dimension size = choice.getPreferredSize();
            choice.setBounds(left + (WIDTH - size.width) / 2, top, size.width, size.height);
            top += size.height + CHOICE_GAP;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            float fade = Math.min(1f, tick / (float) FADE_TICKS);
            if (fade >= 1f) {
                fadeBuffer = null;
                paintScreen(g2);
            } else if (fade > 0f) {
                // The whole screen fades as one picture, so its layers don't show through
                // each other.
                BufferedImage buffer = fadeBuffer();
                Graphics2D offscreen = buffer.createGraphics();
                try {
                    paintScreen(offscreen);
                } finally {
                    offscreen.dispose();
                }
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
                g2.drawImage(buffer, 0, 0, null);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintScreen(Graphics2D g2) {
        g2.setColor(BACKGROUND);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.translate(originX(), originY());
        g2.clipRect(0, 0, WIDTH, HEIGHT);
        scene.draw(g2, tick);
        tablet.draw(g2, WIDTH / 2, TABLET_TOP, values(), preview, tick - TABLET_TICK);
        drawStatus(g2);
    }

    private BufferedImage fadeBuffer() {
        int width = Math.max(1, getWidth());
        int height = Math.max(1, getHeight());
        if (fadeBuffer == null || fadeBuffer.getWidth() != width
                || fadeBuffer.getHeight() != height) {
            fadeBuffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }
        return fadeBuffer;
    }

    private String[] values() {
        RunResultsState state = results.getState();
        return new String[] {
            state.getEnemiesDefeated(), state.getTimeSurvived(), state.getWavesCleared(),
            state.getScore(),
        };
    }

    private void drawStatus(Graphics2D g2) {
        if (status.isEmpty()) {
            return;
        }
        Color color = STATUS;
        if (statusWarning) {
            color = STATUS_WARNING;
        }
        List<String> lines = PixelText.wrap(g2.getFontMetrics(statusFont), status, STATUS_WIDTH);
        int lineHeight = g2.getFontMetrics(statusFont).getAscent() + STATUS_LINE_GAP;
        int baseline = STATUS_BASELINE;
        for (String line : lines) {
            PixelText.drawCentered(g2, statusFont, line, WIDTH / 2, baseline, color,
                    STATUS_OUTLINE, STATUS_OUTLINE_WIDTH);
            baseline += lineHeight;
        }
    }

    private TitleMenuItem addChoice(String label, Runnable action) {
        TitleMenuItem choice = new TitleMenuItem(label, CHOICE_SIZE, cursor);
        choice.pickWithEnterOnly();
        choice.addActionListener(event -> action.run());
        selection.add(choices.size(), choice);
        choices.add(choice);
        add(choice);
        return choice;
    }

    private void startIntro() {
        tick = 0;
        revealed = false;
        setOpaque(false);
        setChoicesVisible(false);
        animation.restart();
    }

    private void advance() {
        tick++;
        cursor.advance();
        if (tick >= FADE_TICKS && !isOpaque()) {
            // From now on the scene covers the arena, which need not be painted underneath.
            setOpaque(true);
        }
        if (!revealed && tick >= CHOICES_TICK) {
            reveal();
        }
        repaint();
    }

    private void reveal() {
        final boolean focused = isFocusOwner();
        revealed = true;
        setChoicesVisible(true);
        updateChoices();
        if (focused) {
            selection.focusHighlighted();
        }
        repaint();
    }

    private void setChoicesVisible(boolean visible) {
        for (TitleMenuItem choice : choices) {
            choice.setVisible(visible);
        }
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
        updateChoices();
        worker.execute(() -> {
            try {
                controller.saveRunCard(destination, picture);
            } finally {
                SwingUtilities.invokeLater(() -> {
                    saving = false;
                    updateChoices();
                });
            }
        });
    }

    private void showCardState() {
        RunCardState state = card.getState();
        preview = decode(state.getPreviewPng());
        setStatus(state.getMessage(), state.isError());
        updateChoices();
    }

    private void showRetryState() {
        RetryRunState state = retry.getState();
        if (state.getMessage().isEmpty()) {
            RunCardState saved = card.getState();
            setStatus(saved.getMessage(), saved.isError());
        } else {
            setStatus(state.getMessage(), state.isError());
        }
        updateChoices();
    }

    private void setStatus(String message, boolean warning) {
        status = message;
        statusWarning = warning;
        repaint();
    }

    /** Enables the choices that can be picked now and keeps the highlight on one of them. */
    private void updateChoices() {
        boolean retrying = retry.getState().isWorking();
        boolean cardBusy = saving || card.getState().isBusy();
        retryChoice.setEnabled(!retrying && !cardBusy);
        saveChoice.setEnabled(!retrying && !cardBusy);
        quitChoice.setEnabled(!retrying);
        boolean hadFocus = false;
        for (TitleMenuItem choice : choices) {
            hadFocus = hadFocus || choice.isFocusOwner();
        }
        selection.settle();
        TitleMenuItem highlighted = selection.highlighted();
        if (hadFocus && highlighted != null && !highlighted.isFocusOwner()) {
            highlighted.requestFocusInWindow();
        }
        repaint();
    }

    private int originX() {
        return Math.max(0, (getWidth() - WIDTH) / 2);
    }

    private int originY() {
        return Math.max(0, (getHeight() - HEIGHT) / 2);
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

    private static void onSwingThread(Runnable work) {
        if (SwingUtilities.isEventDispatchThread()) {
            work.run();
        } else {
            SwingUtilities.invokeLater(work);
        }
    }
}
