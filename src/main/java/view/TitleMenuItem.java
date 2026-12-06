package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Collections;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.KeyStroke;

/**
 * One choice on a title-screen menu: just its words in the blocky menu font, outlined, with no
 * box around them. The highlighted choice turns gold and gets the fireball cursor; a choice
 * that can't be picked fades. An optional detail line underneath can explain the choice, such
 * as what a saved run holds or why it can't be loaded.
 *
 * <p>It is a real button: Space or Enter picks it while it has keyboard focus, and clicking
 * picks it.
 */
final class TitleMenuItem extends JButton {
    /** Colour of an ordinary choice. */
    static final Color LABEL = new Color(236, 228, 248);
    /** Colour of the highlighted choice. */
    static final Color HIGHLIGHT = new Color(255, 210, 92);
    /** Colour of a choice that can't be picked. */
    static final Color UNAVAILABLE = new Color(112, 100, 136);

    private static final Color OUTLINE = new Color(22, 12, 34);
    private static final Color DETAIL = new Color(196, 182, 226);
    private static final Color WARNING = new Color(255, 146, 140);
    private static final float DETAIL_SIZE = GameFonts.TEXT_GRID * 2;
    private static final int DETAIL_OUTLINE = 2;
    private static final int DETAIL_GAP = 2;
    private static final int DETAIL_MAX_WIDTH = 560;
    private static final int CURSOR_GAP = 14;
    private static final int PADDING = 6;
    private static final String CHOOSE = "choose";
    /** An action name with no action, which switches a key binding off. */
    private static final String IGNORE = "none";

    private final MenuCursor cursor;
    private final Font labelFont;
    private final Font detailFont = GameFonts.text(DETAIL_SIZE);
    private final int outline;
    private String detail = "";
    private boolean warning;
    private boolean highlighted;

    /**
     * Creates a choice.
     *
     * @param label    the words shown; also the button's text
     * @param size     the words' point size; multiples of 8 stay sharpest
     * @param cursor   the cursor drawn beside the choice while it is highlighted
     */
    TitleMenuItem(String label, float size, MenuCursor cursor) {
        super(label);
        this.cursor = cursor;
        this.labelFont = GameFonts.bold(size);
        this.outline = Math.max(2, Math.round(size / GameFonts.TEXT_GRID) - 1);
        setFont(labelFont);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), CHOOSE);
        getActionMap().put(CHOOSE, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                doClick(0);
            }
        });
    }

    /**
     * Stops Space from picking this choice, leaving Enter and clicks. For screens that open in
     * the middle of play, where Space may still be held down for the shield: releasing it
     * would otherwise pick whichever choice had just taken focus.
     */
    void pickWithEnterOnly() {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), IGNORE);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, true),
                IGNORE);
    }

    /**
     * Sets the line shown under the choice.
     *
     * @param text    the detail; empty to show none
     * @param warning whether it reports a problem, which draws it in red
     */
    void setDetail(String text, boolean warning) {
        this.detail = text;
        this.warning = warning;
        revalidate();
        repaint();
    }

    /**
     * Returns the line shown under the choice.
     *
     * @return the detail, empty when there is none
     */
    String getDetail() {
        return detail;
    }

    /**
     * Returns whether the detail line reports a problem.
     *
     * @return {@code true} if the detail is drawn as a warning
     */
    boolean isWarning() {
        return warning;
    }

    /**
     * Marks or unmarks this as the highlighted choice.
     *
     * @param highlighted whether it is the highlighted choice
     */
    void setHighlighted(boolean highlighted) {
        this.highlighted = highlighted;
        repaint();
    }

    /**
     * Returns whether this is the highlighted choice.
     *
     * @return {@code true} while highlighted
     */
    boolean isHighlighted() {
        return highlighted;
    }

    /**
     * Returns the colour the words are drawn in now.
     *
     * @return {@link #UNAVAILABLE} while disabled, {@link #HIGHLIGHT} while highlighted, and
     *     {@link #LABEL} otherwise
     */
    Color labelColor() {
        if (!isEnabled()) {
            return UNAVAILABLE;
        }
        if (highlighted) {
            return HIGHLIGHT;
        }
        return LABEL;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics labelMetrics = getFontMetrics(labelFont);
        FontMetrics detailMetrics = getFontMetrics(detailFont);
        int width = labelMetrics.stringWidth(getText());
        for (String line : detailLines(detailMetrics)) {
            width = Math.max(width, detailMetrics.stringWidth(line));
        }
        int side = cursor.width() + CURSOR_GAP;
        int height = labelMetrics.getAscent() + PADDING * 2
                + detailLines(detailMetrics).size() * (detailMetrics.getAscent() + DETAIL_GAP);
        return new Dimension(width + side * 2, height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            FontMetrics labelMetrics = g2.getFontMetrics(labelFont);
            int center = getWidth() / 2;
            int labelWidth = labelMetrics.stringWidth(getText());
            int baseline = PADDING + labelMetrics.getAscent();
            PixelText.draw(g2, labelFont, getText(), center - labelWidth / 2, baseline,
                    labelColor(), OUTLINE, outline);
            if (highlighted && isEnabled()) {
                int middle = baseline - labelMetrics.getAscent() / 2;
                cursor.draw(g2, center - labelWidth / 2 - CURSOR_GAP, middle);
            }
            drawDetail(g2, baseline);
        } finally {
            g2.dispose();
        }
    }

    private void drawDetail(Graphics2D g2, int labelBaseline) {
        FontMetrics metrics = g2.getFontMetrics(detailFont);
        Color color = DETAIL;
        if (warning) {
            color = WARNING;
        }
        int baseline = labelBaseline + PADDING;
        for (String line : detailLines(metrics)) {
            baseline += metrics.getAscent() + DETAIL_GAP;
            PixelText.drawCentered(g2, detailFont, line, getWidth() / 2, baseline, color,
                    OUTLINE, DETAIL_OUTLINE);
        }
    }

    private List<String> detailLines(FontMetrics metrics) {
        if (detail.isEmpty()) {
            return Collections.emptyList();
        }
        return PixelText.wrap(metrics, detail, DETAIL_MAX_WIDTH);
    }
}
