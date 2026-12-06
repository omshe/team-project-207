package view;

import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Keeps one choice of a menu highlighted. The arrow keys (or W and S) move the highlight up
 * and down, skipping choices that are hidden or can't be picked; pointing at a choice with the
 * mouse highlights it; and the highlighted choice holds keyboard focus, so Space or Enter
 * picks it.
 */
final class MenuSelection {
    /** Action-map key of the action that moves the highlight up. */
    static final String UP = "menuUp";
    /** Action-map key of the action that moves the highlight down. */
    static final String DOWN = "menuDown";

    private final List<TitleMenuItem> items = new ArrayList<>();
    private TitleMenuItem highlighted;

    /**
     * Creates a selection whose keys work while focus is anywhere inside a component.
     *
     * @param keyScope the component holding the choices
     */
    MenuSelection(JComponent keyScope) {
        InputMap keys = keyScope.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), UP);
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_W, 0), UP);
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), DOWN);
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_S, 0), DOWN);
        ActionMap actions = keyScope.getActionMap();
        actions.put(UP, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                move(-1);
            }
        });
        actions.put(DOWN, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                move(1);
            }
        });
    }

    /**
     * Adds a choice at a position in the up-and-down order.
     *
     * @param index where it goes, from 0 (top) to the number of choices (bottom)
     * @param item  the choice
     */
    void add(int index, TitleMenuItem item) {
        items.add(index, item);
        item.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                highlight(item);
            }
        });
        item.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (canPick(item)) {
                    highlight(item);
                    item.requestFocusInWindow();
                }
            }
        });
        if (highlighted == null && canPick(item)) {
            highlight(item);
        }
    }

    /**
     * Returns the highlighted choice.
     *
     * @return the highlighted choice, or {@code null} if none can be picked
     */
    TitleMenuItem highlighted() {
        return highlighted;
    }

    /**
     * Highlights a choice without moving keyboard focus.
     *
     * @param item one of this selection's choices
     */
    void highlight(TitleMenuItem item) {
        for (TitleMenuItem other : items) {
            other.setHighlighted(other == item);
        }
        highlighted = item;
    }

    /**
     * Moves the highlight to the next choice that can be picked, wrapping around the ends, and
     * moves keyboard focus with it.
     *
     * @param step 1 to move down, -1 to move up
     */
    void move(int step) {
        int start = items.indexOf(highlighted);
        for (int count = 1; count <= items.size(); count++) {
            TitleMenuItem next = items.get(Math.floorMod(start + step * count, items.size()));
            if (canPick(next)) {
                highlight(next);
                next.requestFocusInWindow();
                return;
            }
        }
    }

    /**
     * Makes sure a choice that can be picked is highlighted: keeps the current one if it still
     * can be, otherwise highlights the topmost one that can. While none can be picked (the
     * whole menu is waiting), the old highlight is kept so it comes back afterwards; a
     * disabled choice never shows its highlight.
     */
    void settle() {
        if (highlighted != null && canPick(highlighted)) {
            return;
        }
        for (TitleMenuItem item : items) {
            if (canPick(item)) {
                highlight(item);
                return;
            }
        }
    }

    /**
     * Gives keyboard focus to a choice and highlights it.
     *
     * @param item one of this selection's choices
     * @return {@code false} if focus certainly cannot move there, otherwise {@code true}
     */
    boolean focus(TitleMenuItem item) {
        highlight(item);
        return item.requestFocusInWindow();
    }

    /**
     * Gives keyboard focus to the highlighted choice, after making sure one is highlighted.
     *
     * @return {@code false} if no choice can be picked or focus certainly cannot move there,
     *     otherwise {@code true}
     */
    boolean focusHighlighted() {
        settle();
        if (highlighted == null) {
            return false;
        }
        return highlighted.requestFocusInWindow();
    }

    private static boolean canPick(TitleMenuItem item) {
        return item.isVisible() && item.isEnabled();
    }
}
