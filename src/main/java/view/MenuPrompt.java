package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * A question asked over the title screen, such as whether to replace a saved run: the screen
 * darkens and a stone-framed box shows the question above two answers. While it is open,
 * nothing underneath can be clicked. The safer answer (the second) starts highlighted, and
 * Escape picks it.
 */
final class MenuPrompt extends JPanel {
    private static final Color SCRIM = new Color(6, 3, 12, 170);
    private static final Color FRAME_DARK = new Color(16, 8, 26);
    private static final Color FRAME_STONE = new Color(92, 84, 124);
    private static final Color FRAME_LIGHT = new Color(150, 140, 190);
    private static final Color FILL = new Color(34, 24, 54, 245);
    private static final Color TEXT = new Color(236, 228, 248);
    private static final Color OUTLINE = new Color(16, 8, 26);
    private static final float TEXT_SIZE = GameFonts.TEXT_GRID * 2;
    private static final float ANSWER_SIZE = GameFonts.TEXT_GRID * 3;
    private static final int BOX_WIDTH = 560;
    private static final int PADDING = 28;
    private static final int LINE_GAP = 8;
    private static final int ANSWERS_GAP = 20;
    private static final int BORDER = 4;
    private static final int BEVEL = 2;
    private static final int NOTCH = 4;
    private static final String DISMISS = "dismiss";

    private final TitleMenuItem confirm;
    private final TitleMenuItem cancel;
    private final MenuSelection selection = new MenuSelection(this);
    private final Font textFont = GameFonts.text(TEXT_SIZE);
    private String message = "";

    /**
     * Creates a closed prompt.
     *
     * @param confirmLabel  the first answer, which goes ahead
     * @param confirmAction what the first answer does
     * @param cancelLabel   the second answer, which backs out
     * @param cancelAction  what the second answer (or Escape) does
     * @param cursor        the cursor drawn beside the highlighted answer
     */
    MenuPrompt(String confirmLabel, Runnable confirmAction, String cancelLabel,
               Runnable cancelAction, MenuCursor cursor) {
        setLayout(null);
        setOpaque(false);
        setVisible(false);
        confirm = new TitleMenuItem(confirmLabel, ANSWER_SIZE, cursor);
        cancel = new TitleMenuItem(cancelLabel, ANSWER_SIZE, cursor);
        confirm.addActionListener(event -> confirmAction.run());
        cancel.addActionListener(event -> cancelAction.run());
        add(confirm);
        add(cancel);
        selection.add(0, confirm);
        selection.add(1, cancel);
        selection.highlight(cancel);
        // Swallows clicks so the menu underneath can't be used while the question is open.
        addMouseListener(new MouseAdapter() {
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), DISMISS);
        getActionMap().put(DISMISS, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (cancel.isEnabled()) {
                    cancel.doClick(0);
                }
            }
        });
    }

    /**
     * Shows the prompt with a question, highlighting the safer answer if it was closed.
     * Asking again while open only updates the question.
     *
     * @param question the question; wrapped to fit the box
     */
    void open(String question) {
        message = question;
        if (!isVisible()) {
            setVisible(true);
            selection.focus(cancel);
        }
        revalidate();
        repaint();
    }

    /** Hides the prompt. */
    void close() {
        setVisible(false);
    }

    /**
     * Returns the question being asked.
     *
     * @return the question, or empty if none has been asked
     */
    String getMessage() {
        return message;
    }

    /**
     * Enables or disables both answers, for example while the answer is being carried out.
     *
     * @param enabled whether the answers can be picked
     */
    void setAnswersEnabled(boolean enabled) {
        confirm.setEnabled(enabled);
        cancel.setEnabled(enabled);
    }

    /**
     * Gives keyboard focus to the highlighted answer.
     *
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    @Override
    public boolean requestFocusInWindow() {
        return selection.focusHighlighted();
    }

    @Override
    public void doLayout() {
        Box box = box();
        Dimension confirmSize = confirm.getPreferredSize();
        Dimension cancelSize = cancel.getPreferredSize();
        int center = getWidth() / 2;
        int top = box.answersTop;
        confirm.setBounds(center - confirmSize.width / 2, top, confirmSize.width,
                confirmSize.height);
        cancel.setBounds(center - cancelSize.width / 2, top + confirmSize.height,
                cancelSize.width, cancelSize.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(SCRIM);
            g2.fillRect(0, 0, getWidth(), getHeight());
            Box box = box();
            drawFrame(g2, box.left, box.top, BOX_WIDTH, box.height);
            FontMetrics metrics = g2.getFontMetrics(textFont);
            int baseline = box.top + PADDING;
            for (String line : lines(metrics)) {
                baseline += metrics.getAscent();
                PixelText.drawCentered(g2, textFont, line, getWidth() / 2, baseline, TEXT,
                        OUTLINE, 2);
                baseline += LINE_GAP;
            }
        } finally {
            g2.dispose();
        }
    }

    /** A box with notched corners: a dark edge, a stone border lit along its top and left. */
    private static void drawFrame(Graphics2D g2, int left, int top, int width, int height) {
        g2.setColor(FRAME_DARK);
        g2.fillRect(left + NOTCH, top, width - NOTCH * 2, height);
        g2.fillRect(left, top + NOTCH, width, height - NOTCH * 2);
        g2.setColor(FRAME_STONE);
        int inset = BEVEL;
        g2.fillRect(left + inset + NOTCH, top + inset, width - (inset + NOTCH) * 2,
                height - inset * 2);
        g2.fillRect(left + inset, top + inset + NOTCH, width - inset * 2,
                height - (inset + NOTCH) * 2);
        g2.setColor(FRAME_LIGHT);
        g2.fillRect(left + inset + NOTCH, top + inset, width - (inset + NOTCH) * 2, BEVEL);
        g2.fillRect(left + inset, top + inset + NOTCH, BEVEL, height - (inset + NOTCH) * 2);
        g2.setColor(FILL);
        int fill = inset + BORDER;
        g2.fillRect(left + fill, top + fill, width - fill * 2, height - fill * 2);
    }

    private List<String> lines(FontMetrics metrics) {
        return PixelText.wrap(metrics, message, BOX_WIDTH - PADDING * 2);
    }

    private Box box() {
        FontMetrics metrics = getFontMetrics(textFont);
        int textHeight = lines(metrics).size() * (metrics.getAscent() + LINE_GAP);
        int answersHeight = confirm.getPreferredSize().height
                + cancel.getPreferredSize().height;
        int height = PADDING + textHeight + ANSWERS_GAP + answersHeight + PADDING;
        int left = (getWidth() - BOX_WIDTH) / 2;
        int top = (getHeight() - height) / 2;
        return new Box(left, top, height, top + PADDING + textHeight + ANSWERS_GAP);
    }

    /** Where the box sits for the current question. */
    private static final class Box {
        private final int left;
        private final int top;
        private final int height;
        private final int answersTop;

        private Box(int left, int top, int height, int answersTop) {
            this.left = left;
            this.top = top;
            this.height = height;
            this.answersTop = answersTop;
        }
    }
}
