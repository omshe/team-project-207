package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the question box that asks before replacing a saved run. */
class MenuPromptTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;

    private final List<String> answers = new ArrayList<>();

    @Test
    void startsClosedAndOpensWithTheSaferAnswerHighlighted() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuPrompt prompt = prompt();
            assertFalse(prompt.isVisible());

            prompt.open("Replace the saved run?");

            assertTrue(prompt.isVisible());
            assertEquals("Replace the saved run?", prompt.getMessage());
            assertTrue(answer(prompt, "Cancel").isHighlighted());
            assertFalse(answer(prompt, "Replace saved run").isHighlighted());
        });
    }

    @Test
    void answersRunTheirActionsAndEscapeCancels() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuPrompt prompt = prompt();
            prompt.open("Replace the saved run?");

            answer(prompt, "Replace saved run").doClick();
            answer(prompt, "Cancel").doClick();
            Object key = prompt.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            prompt.getActionMap().get(key).actionPerformed(new ActionEvent(prompt, 0, "esc"));

            assertEquals(List.of("confirm", "cancel", "cancel"), answers);
        });
    }

    @Test
    void escapeDoesNothingWhileTheAnswersAreDisabled() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuPrompt prompt = prompt();
            prompt.open("Replace the saved run?");
            prompt.setAnswersEnabled(false);

            Object key = prompt.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            prompt.getActionMap().get(key).actionPerformed(new ActionEvent(prompt, 0, "esc"));

            assertFalse(answer(prompt, "Cancel").isEnabled());
            assertEquals(List.of(), answers);
        });
    }

    @Test
    void laysTheAnswersOutInsideTheMiddleOfTheScreen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuPrompt prompt = prompt();
            prompt.open("Replace the saved run? Its unfinished progress will be lost.");
            prompt.setSize(WIDTH, HEIGHT);
            prompt.doLayout();

            TitleMenuItem confirm = answer(prompt, "Replace saved run");
            TitleMenuItem cancel = answer(prompt, "Cancel");
            assertEquals(WIDTH / 2, confirm.getX() + confirm.getWidth() / 2, 1);
            assertTrue(cancel.getY() >= confirm.getY() + confirm.getHeight());
            assertTrue(confirm.getY() > HEIGHT / 4 && cancel.getY() < HEIGHT * 3 / 4);
        });
    }

    @Test
    void closeHidesThePrompt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MenuPrompt prompt = prompt();
            prompt.open("Replace the saved run?");

            prompt.close();

            assertFalse(prompt.isVisible());
        });
    }

    private MenuPrompt prompt() {
        return new MenuPrompt("Replace saved run", () -> answers.add("confirm"), "Cancel",
                () -> answers.add("cancel"), new MenuCursor());
    }

    private static TitleMenuItem answer(MenuPrompt prompt, String label) {
        for (Component child : prompt.getComponents()) {
            if (child instanceof TitleMenuItem && label.equals(((TitleMenuItem) child).getText())) {
                return (TitleMenuItem) child;
            }
        }
        throw new AssertionError("No answer labelled " + label);
    }
}
