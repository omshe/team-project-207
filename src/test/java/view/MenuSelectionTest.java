package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks which menu choice stays highlighted as choices change and keys are pressed. */
class MenuSelectionTest {
    private static final float SIZE = 32f;

    private final JPanel scope = new JPanel();
    private final MenuCursor cursor = new MenuCursor();

    @Test
    void highlightsTheFirstChoiceAddedThatCanBePicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuSelection selection = new MenuSelection(scope);
            TitleMenuItem disabled = item("A");
            disabled.setEnabled(false);
            TitleMenuItem second = item("B");
            selection.add(0, disabled);
            selection.add(1, second);

            assertSame(second, selection.highlighted());
            assertTrue(second.isHighlighted());
            assertFalse(disabled.isHighlighted());
        });
    }

    @Test
    void moveSkipsHiddenAndDisabledChoicesAndWraps() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuSelection selection = new MenuSelection(scope);
            TitleMenuItem top = item("Top");
            selection.add(0, top);
            TitleMenuItem hidden = item("Hidden");
            hidden.setVisible(false);
            selection.add(1, hidden);
            TitleMenuItem disabled = item("Disabled");
            disabled.setEnabled(false);
            selection.add(2, disabled);
            TitleMenuItem bottom = item("Bottom");
            selection.add(3, bottom);

            selection.move(1);
            assertSame(bottom, selection.highlighted());
            selection.move(1);
            assertSame(top, selection.highlighted());
            selection.move(-1);
            assertSame(bottom, selection.highlighted());
        });
    }

    @Test
    void arrowKeyActionsAreBoundOnTheScope() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuSelection selection = new MenuSelection(scope);
            TitleMenuItem top = item("Top");
            TitleMenuItem bottom = item("Bottom");
            selection.add(0, top);
            selection.add(1, bottom);

            scope.getActionMap().get(MenuSelection.DOWN)
                    .actionPerformed(new ActionEvent(scope, 0, MenuSelection.DOWN));
            assertSame(bottom, selection.highlighted());
            scope.getActionMap().get(MenuSelection.UP)
                    .actionPerformed(new ActionEvent(scope, 0, MenuSelection.UP));
            assertSame(top, selection.highlighted());
        });
    }

    @Test
    void settleKeepsPickableHighlightOrFallsBackToTheTop() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuSelection selection = new MenuSelection(scope);
            TitleMenuItem top = item("Top");
            TitleMenuItem bottom = item("Bottom");
            selection.add(0, top);
            selection.add(1, bottom);
            selection.highlight(bottom);

            selection.settle();
            assertSame(bottom, selection.highlighted());

            bottom.setEnabled(false);
            selection.settle();
            assertSame(top, selection.highlighted());
        });
    }

    @Test
    void settleKeepsTheOldHighlightWhileNothingCanBePicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuSelection selection = new MenuSelection(scope);
            TitleMenuItem top = item("Top");
            TitleMenuItem bottom = item("Bottom");
            selection.add(0, top);
            selection.add(1, bottom);
            selection.highlight(bottom);

            top.setEnabled(false);
            bottom.setEnabled(false);
            selection.settle();
            assertSame(bottom, selection.highlighted());

            top.setEnabled(true);
            bottom.setEnabled(true);
            selection.settle();
            assertSame(bottom, selection.highlighted(), "the highlight comes back");
        });
    }

    private TitleMenuItem item(String label) {
        TitleMenuItem item = new TitleMenuItem(label, SIZE, cursor);
        scope.add(item);
        return item;
    }
}
