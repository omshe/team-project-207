package view;

import interface_adapter.pause.PauseMenuController;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * The pause menu: dims the frozen arena and letters "Paused" in the title screen's gold above
 * two choices, Resume and Quit, drawn as the same outlined words with the fireball cursor as
 * the title and death screens. Escape also resumes. Meant to be shown as an overlay above the
 * arena; the words are centred at the game's 960 x 640 view if the panel is larger.
 *
 * <p>Enter or a click picks a choice, but Space does not: the menu opens in the middle of play,
 * when Space may still be held down for the shield.
 */
public class PausePanel extends JPanel {
    /** The title shown above the choices. */
    public static final String TITLE = "Paused";
    /** Label of the choice that resumes the run. */
    public static final String RESUME_LABEL = "Resume";
    /** Label of the choice that quits the game. */
    public static final String QUIT_LABEL = "Quit";
    /** The translucent colour laid over the arena. */
    public static final Color DIM = new Color(10, 6, 20, 170);

    private static final int WIDTH = TitleScene.WIDTH;
    private static final int HEIGHT = TitleScene.HEIGHT;
    /** How far below the title screen's title this one sits, so the menu is centred. */
    private static final int TITLE_DROP = 100;
    private static final float CHOICE_SIZE = GameFonts.TEXT_GRID * 4;
    private static final int CHOICES_TOP = 320;
    private static final int CHOICE_GAP = 6;
    private static final int FRAME_MILLIS = 1000 / 60;
    private static final String RESUME_ACTION = "resume";

    private final TitleLettering lettering = new TitleLettering();
    private final MenuCursor cursor = new MenuCursor();
    private final MenuSelection selection = new MenuSelection(this);
    private final List<TitleMenuItem> choices = new ArrayList<>();
    private final TitleMenuItem resumeChoice;
    private final Timer animation;
    private int tick;

    /**
     * Creates the pause menu.
     *
     * @param controller receives the Resume and Quit choices; must not be null
     * @throws IllegalStateException if a font or the fireball sprite sheet is missing
     */
    public PausePanel(PauseMenuController controller) {
        setLayout(null);
        // Not opaque, so the frozen arena shows through the dimming.
        setOpaque(false);

        resumeChoice = addChoice(RESUME_LABEL, () -> controller.resume());
        addChoice(QUIT_LABEL, () -> controller.quit());

        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), RESUME_ACTION);
        getActionMap().put(RESUME_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                controller.resume();
            }
        });
        // Swallows clicks so they never reach the arena underneath (no casting while paused).
        addMouseListener(new MouseAdapter() {
        });

        // Animates the cursor and the title's shine, only while the menu is showing.
        animation = new Timer(FRAME_MILLIS, event -> advance());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                tick = 0;
                animation.restart();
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
     * Highlights Resume and moves keyboard focus to it, so Enter or Escape resumes straight
     * away, whichever choice was highlighted when the menu last closed.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return selection.focus(resumeChoice);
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
            g2.setColor(DIM);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.translate(originX(), originY());
            lettering.drawFooter(g2, HEIGHT);
            g2.translate(0, TITLE_DROP);
            lettering.drawName(g2, TITLE, WIDTH, tick);
        } finally {
            g2.dispose();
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

    private void advance() {
        tick++;
        cursor.advance();
        repaint();
    }

    private int originX() {
        return Math.max(0, (getWidth() - WIDTH) / 2);
    }

    private int originY() {
        return Math.max(0, (getHeight() - HEIGHT) / 2);
    }
}
