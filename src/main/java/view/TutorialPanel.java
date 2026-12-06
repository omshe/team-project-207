package view;

import interface_adapter.tutorial.TutorialController;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * The tutorial screen, opened from the title menu: how to cast each spell (the shape to draw,
 * with the wizard casting it at slimes) and how to block, over the title screen's hall, with a
 * Back choice that returns to the menu. Escape also goes back. Back is picked with Enter or a
 * click but not Space, so a player trying out "Space to block" stays on the screen.
 *
 * <p>The scene is drawn at the game's 960 x 640 view and centred if the panel is larger. It
 * animates at 60 frames per second while the panel is showing, and its demos start again from
 * the beginning each time it opens.
 */
public class TutorialPanel extends JPanel {
    /** The heading across the top of the screen. */
    public static final String TITLE = "Tutorial";
    /** Label of the choice that returns to the main menu. */
    public static final String BACK_LABEL = "Back";

    private static final String BACK_ACTION = "back";
    private static final float CHOICE_SIZE = GameFonts.TEXT_GRID * 4;
    private static final int FRAME_MILLIS = 1000 / 60;

    private final TutorialScene scene = new TutorialScene();
    private final MenuCursor cursor = new MenuCursor();
    private final MenuSelection selection = new MenuSelection(this);
    private final TitleMenuItem backChoice;
    private final Timer animation;
    private int tick;

    /**
     * Creates the tutorial screen.
     *
     * @param controller receives the Back choice and Escape; must not be null
     * @param width      preferred panel width in pixels
     * @param height     preferred panel height in pixels
     * @throws IllegalStateException if a tile, sprite sheet or font is missing
     */
    public TutorialPanel(TutorialController controller, int width, int height) {
        setLayout(null);
        setPreferredSize(new Dimension(width, height));
        setBackground(MainMenuPanel.BACKGROUND);
        setDoubleBuffered(true);

        backChoice = new TitleMenuItem(BACK_LABEL, CHOICE_SIZE, cursor);
        backChoice.pickWithEnterOnly();
        backChoice.addActionListener(event -> controller.back());
        selection.add(0, backChoice);
        add(backChoice);

        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), BACK_ACTION);
        getActionMap().put(BACK_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                controller.back();
            }
        });

        // Animates the scene at the game's 60 ticks per second, only while shown.
        animation = new Timer(FRAME_MILLIS, event -> advance());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                tick = 0;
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
     * Moves keyboard focus to the Back choice, so Enter or Escape goes back straight away.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return selection.focus(backChoice);
    }

    @Override
    public void doLayout() {
        Dimension size = backChoice.getPreferredSize();
        backChoice.setBounds(originX() + (TutorialScene.WIDTH - size.width) / 2,
                originY() + TutorialScene.BACK_TOP, size.width, size.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.translate(originX(), originY());
            g2.clipRect(0, 0, TutorialScene.WIDTH, TutorialScene.HEIGHT);
            scene.draw(g2, TITLE, tick);
        } finally {
            g2.dispose();
        }
    }

    private void advance() {
        tick++;
        cursor.advance();
        repaint();
    }

    private int originX() {
        return Math.max(0, (getWidth() - TutorialScene.WIDTH) / 2);
    }

    private int originY() {
        return Math.max(0, (getHeight() - TutorialScene.HEIGHT) / 2);
    }
}
