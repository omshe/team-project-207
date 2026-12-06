package view;

import interface_adapter.main_menu.MainMenuController;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * The title screen: the SpellBound title over a torch-lit dungeon hall, the wizard wrapped in
 * the heal effect facing a slime and a skeleton archer, and a column of choices (New Run,
 * Tutorial and Exit, plus any added between New Run and Tutorial) that call the main menu
 * controller. A status line under the choices reports what the menu is doing, and a prompt can
 * ask a question over the whole screen.
 *
 * <p>The scene is drawn at the game's 960 x 640 view and centred if the panel is larger. It
 * animates at 60 frames per second while the panel is showing.
 */
public class MainMenuPanel extends JPanel {
    /** The title shown at the top of the menu. */
    public static final String TITLE = "SpellBound";
    /** Label of the choice that starts a new run. */
    public static final String PLAY_LABEL = "New Run";
    /** Label of the choice that opens the tutorial. */
    public static final String TUTORIAL_LABEL = "Tutorial";
    /** Label of the choice that quits the game. */
    public static final String EXIT_LABEL = "Exit";
    /** Colour around the scene when the panel is larger than it. */
    public static final Color BACKGROUND = Color.BLACK;
    /** The title's main fill colour. */
    public static final Color TITLE_COLOR = TitleLettering.GOLD;

    private static final float CHOICE_SIZE = GameFonts.TEXT_GRID * 4;
    private static final int CHOICES_TOP = 262;
    private static final int CHOICE_GAP = 6;
    private static final float STATUS_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int STATUS_BASELINE = 580;
    private static final int STATUS_WIDTH = 640;
    private static final int STATUS_LINE_GAP = 4;
    private static final Color STATUS = new Color(222, 212, 244);
    private static final Color STATUS_WARNING = new Color(255, 146, 140);
    private static final Color STATUS_OUTLINE = new Color(16, 8, 26);
    private static final int STATUS_OUTLINE_WIDTH = 2;
    private static final int FRAME_MILLIS = 1000 / 60;

    private final TitleScene scene;
    private final MenuCursor cursor = new MenuCursor();
    private final MenuSelection selection = new MenuSelection(this);
    private final List<TitleMenuItem> choices = new ArrayList<>();
    private final TitleMenuItem playChoice;
    private final TitleMenuItem tutorialChoice;
    private final TitleMenuItem exitChoice;
    private final Font statusFont = GameFonts.text(STATUS_SIZE);
    private final Timer animation;
    private MenuPrompt prompt;
    private String status = "";
    private boolean statusWarning;
    private int tick;

    /**
     * Creates the menu.
     *
     * @param controller receives the New Run, Tutorial and Exit choices; must not be null
     * @param wizard     draws the idle wizard; must have an IDLE animation
     * @param width      preferred panel width in pixels
     * @param height     preferred panel height in pixels
     * @throws IllegalStateException if a tile, sprite sheet or font is missing
     */
    public MainMenuPanel(MainMenuController controller, PlayerSprite wizard,
                         int width, int height) {
        this.scene = new TitleScene(wizard);
        setLayout(null);
        setPreferredSize(new Dimension(width, height));
        setBackground(BACKGROUND);
        setDoubleBuffered(true);

        playChoice = addChoiceAt(choices.size(), PLAY_LABEL, () -> controller.play());
        tutorialChoice = addChoiceAt(choices.size(), TUTORIAL_LABEL,
                () -> controller.tutorial());
        exitChoice = addChoiceAt(choices.size(), EXIT_LABEL, () -> controller.exit());

        // Animates the scene at the game's 60 ticks per second, only while shown.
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
     * Adds a choice just above Tutorial, so the menu's own Tutorial and Exit stay at the bottom.
     *
     * @param label  the choice's words
     * @param action what picking it does
     * @return the new choice, so its caller can enable it, hide it or give it a detail line
     */
    TitleMenuItem addChoice(String label, Runnable action) {
        return addChoiceAt(choices.indexOf(tutorialChoice), label, action);
    }

    /**
     * Adds a question box that opens over the whole menu. Only one prompt can be added.
     *
     * @param confirmLabel  the answer that goes ahead
     * @param confirm       what that answer does
     * @param cancelLabel   the answer that backs out, highlighted when the prompt opens
     * @param cancel        what that answer (or Escape) does
     * @return the closed prompt
     * @throws IllegalStateException if a prompt was already added
     */
    MenuPrompt addPrompt(String confirmLabel, Runnable confirm, String cancelLabel,
                         Runnable cancel) {
        if (prompt != null) {
            throw new IllegalStateException("The menu already has a prompt");
        }
        prompt = new MenuPrompt(confirmLabel, confirm, cancelLabel, cancel, cursor);
        // Index 0 is painted last, so the prompt covers the choices.
        add(prompt, 0);
        return prompt;
    }

    /**
     * Enables or disables the New Run, Tutorial and Exit choices, for example while saved
     * progress is being checked.
     *
     * @param enabled whether New Run, Tutorial and Exit can be picked
     */
    public void setActionsEnabled(boolean enabled) {
        playChoice.setEnabled(enabled);
        tutorialChoice.setEnabled(enabled);
        exitChoice.setEnabled(enabled);
        refreshChoices();
    }

    /**
     * Sets the line under the choices that reports what the menu is doing.
     *
     * @param message the message; empty to show none
     * @param warning whether it reports a problem, which draws it in red
     */
    void setStatus(String message, boolean warning) {
        status = message;
        statusWarning = warning;
        repaint();
    }

    /**
     * Returns the line under the choices.
     *
     * @return the status message, empty when there is none
     */
    String getStatus() {
        return status;
    }

    /**
     * Lays the choices out again and keeps a choice that can be picked highlighted, after a
     * choice was enabled, disabled, shown, hidden or given a new detail line. If keyboard
     * focus was on a choice that can no longer be picked, it moves to the new highlight.
     */
    void refreshChoices() {
        boolean hadFocus = false;
        for (TitleMenuItem choice : choices) {
            hadFocus = hadFocus || choice.isFocusOwner();
        }
        selection.settle();
        TitleMenuItem highlighted = selection.highlighted();
        if (hadFocus && highlighted != null && !highlighted.isFocusOwner()) {
            highlighted.requestFocusInWindow();
        }
        revalidate();
        repaint();
    }

    /**
     * Moves keyboard focus to the highlighted choice (New Run when the menu opens), so Space or
     * Enter picks it straight away. While a prompt is open, focus goes to its answer instead.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        if (prompt != null && prompt.isVisible()) {
            return prompt.requestFocusInWindow();
        }
        return selection.focusHighlighted();
    }

    /** The prompt overlaps the choices, so children must paint in order. */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    public void doLayout() {
        int left = originX();
        int top = originY() + CHOICES_TOP;
        for (TitleMenuItem choice : choices) {
            if (!choice.isVisible()) {
                continue;
            }
            Dimension size = choice.getPreferredSize();
            choice.setBounds(left + (TitleScene.WIDTH - size.width) / 2, top, size.width,
                    size.height);
            top += size.height + CHOICE_GAP;
        }
        if (prompt != null) {
            prompt.setBounds(0, 0, getWidth(), getHeight());
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.translate(originX(), originY());
            g2.clipRect(0, 0, TitleScene.WIDTH, TitleScene.HEIGHT);
            scene.draw(g2, TITLE, tick);
            drawStatus(g2);
        } finally {
            g2.dispose();
        }
    }

    private TitleMenuItem addChoiceAt(int index, String label, Runnable action) {
        TitleMenuItem choice = new TitleMenuItem(label, CHOICE_SIZE, cursor);
        choice.addActionListener(event -> action.run());
        choices.add(index, choice);
        selection.add(index, choice);
        add(choice);
        return choice;
    }

    private void advance() {
        tick++;
        cursor.advance();
        repaint();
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
        int baseline = STATUS_BASELINE - (lines.size() - 1) * lineHeight;
        for (String line : lines) {
            PixelText.drawCentered(g2, statusFont, line, TitleScene.WIDTH / 2, baseline, color,
                    STATUS_OUTLINE, STATUS_OUTLINE_WIDTH);
            baseline += lineHeight;
        }
    }

    private int originX() {
        return Math.max(0, (getWidth() - TitleScene.WIDTH) / 2);
    }

    private int originY() {
        return Math.max(0, (getHeight() - TitleScene.HEIGHT) / 2);
    }
}
