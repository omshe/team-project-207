package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.load_run.LoadRunState;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.main_menu.MainMenuController;
import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuState;
import interface_adapter.run.RunMenuViewModel;
import interface_adapter.run.RunTaskQueue;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the saved-run choices and the replace prompt on the title menu. */
class RunMenuPanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int WIZARD_SCALE = 6;
    private static final int SAVED_WAVE = 4;
    private static final int SAVED_HEALTH = 7;
    private static final String SAVED_TIME = "0:03:12";
    private static final String NO_SAVE = "No unfinished run is available.";
    private static final String BROKEN = "Unable to load progress: the save is damaged.";
    private static final String REPLACE = "Replace the saved run? Its progress will be lost.";

    private final List<String> requests = new ArrayList<>();
    private final RunMenuViewModel model = new RunMenuViewModel();
    private final LoadRunViewModel saved = new LoadRunViewModel();

    @Test
    void continueIsUnavailableUntilSaveFoundThenShowsItsProgress() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            new RunMenuPanel(menu, controller(), model, saved);
            TitleMenuItem continueChoice = item(menu, RunMenuPanel.CONTINUE_LABEL);
            assertFalse(continueChoice.isEnabled());

            publish(new LoadRunState(false, 0, 0, "", NO_SAVE));
            assertFalse(continueChoice.isEnabled());
            assertEquals(NO_SAVE, continueChoice.getDetail());
            assertFalse(continueChoice.isWarning());

            publish(new LoadRunState(true, SAVED_WAVE, SAVED_HEALTH, SAVED_TIME, ""));
            assertTrue(continueChoice.isEnabled());
            assertEquals("Wave 4  ·  7 HP  ·  0:03:12", continueChoice.getDetail());
        });
    }

    @Test
    void checkSaveAgainAppearsOnlyAfterFailedLoad() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            new RunMenuPanel(menu, controller(), model, saved);
            TitleMenuItem check = item(menu, RunMenuPanel.CHECK_LABEL);
            assertFalse(check.isVisible());

            publish(new LoadRunState(false, 0, 0, "", NO_SAVE));
            assertFalse(check.isVisible(), "a missing save is normal, not a failure");

            publish(new LoadRunState(false, 0, 0, "", BROKEN, true));
            assertTrue(check.isVisible());
            assertTrue(item(menu, RunMenuPanel.CONTINUE_LABEL).isWarning());
            assertEquals(BROKEN, item(menu, RunMenuPanel.CONTINUE_LABEL).getDetail());

            check.doClick();
            assertEquals(List.of("refresh"), requests);
        });
    }

    @Test
    void choicesCallTheControllerInMenuOrder() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            new RunMenuPanel(menu, controller(), model, saved);
            publish(new LoadRunState(true, SAVED_WAVE, SAVED_HEALTH, SAVED_TIME, ""));
            menu.setSize(WIDTH, HEIGHT);
            menu.doLayout();

            TitleMenuItem play = item(menu, MainMenuPanel.PLAY_LABEL);
            TitleMenuItem continueChoice = item(menu, RunMenuPanel.CONTINUE_LABEL);
            TitleMenuItem tutorial = item(menu, MainMenuPanel.TUTORIAL_LABEL);
            TitleMenuItem exit = item(menu, MainMenuPanel.EXIT_LABEL);
            assertTrue(play.getY() < continueChoice.getY());
            assertTrue(continueChoice.getY() < tutorial.getY());
            assertTrue(tutorial.getY() < exit.getY());

            play.doClick();
            continueChoice.doClick();
            tutorial.doClick();
            exit.doClick();
            assertEquals(List.of("new", "continue", "tutorial", "exit"), requests);
        });
    }

    @Test
    void replacingSaveIsConfirmedInPromptOverTheMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            new RunMenuPanel(menu, controller(), model, saved);
            publish(new LoadRunState(true, SAVED_WAVE, SAVED_HEALTH, SAVED_TIME, ""));

            model.setState(new RunMenuState(REPLACE, true, false));
            MenuPrompt prompt = prompt(menu);
            assertTrue(prompt.isVisible());
            assertEquals(REPLACE, prompt.getMessage());
            assertFalse(item(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
            assertFalse(item(menu, RunMenuPanel.CONTINUE_LABEL).isEnabled());
            assertFalse(item(menu, MainMenuPanel.TUTORIAL_LABEL).isEnabled());
            assertFalse(item(menu, MainMenuPanel.EXIT_LABEL).isEnabled());
            assertEquals("", menu.getStatus(), "the question is asked in the prompt");

            item(prompt, RunMenuPanel.CONFIRM_LABEL).doClick();
            item(prompt, RunMenuPanel.CANCEL_LABEL).doClick();
            assertEquals(List.of("confirm", "refresh"), requests);

            model.setState(new RunMenuState("", false, false));
            assertFalse(prompt.isVisible());
            assertTrue(item(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
            assertTrue(item(menu, RunMenuPanel.CONTINUE_LABEL).isEnabled());
        });
    }

    @Test
    void busyWorkDisablesEveryChoiceAndShowsItsMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainMenuPanel menu = menu();
            new RunMenuPanel(menu, controller(), model, saved);
            publish(new LoadRunState(true, SAVED_WAVE, SAVED_HEALTH, SAVED_TIME, ""));

            model.setBusy(true);
            model.setState(new RunMenuState("Preparing new run...", false, false));

            assertFalse(item(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
            assertFalse(item(menu, RunMenuPanel.CONTINUE_LABEL).isEnabled());
            assertFalse(item(menu, MainMenuPanel.TUTORIAL_LABEL).isEnabled());
            assertFalse(item(menu, MainMenuPanel.EXIT_LABEL).isEnabled());
            assertEquals("Preparing new run...", menu.getStatus());

            model.setBusy(false);
            model.setState(new RunMenuState("", false, false));
            assertEquals("", menu.getStatus());
            assertTrue(item(menu, MainMenuPanel.PLAY_LABEL).isEnabled());
        });
    }

    @Test
    void savedRunDetailFallsBackToTheLoadMessage() {
        assertEquals("", RunMenuPanel.savedRunDetail(new LoadRunState()));
        assertEquals(NO_SAVE,
                RunMenuPanel.savedRunDetail(new LoadRunState(false, 0, 0, "", NO_SAVE)));
    }

    private void publish(LoadRunState state) {
        saved.setState(state);
        saved.firePropertyChanged();
    }

    private MainMenuPanel menu() {
        return new MainMenuPanel(new MainMenuController(() -> requests.add("new"),
                () -> requests.add("exit"), () -> requests.add("tutorial")),
                PlayerSprite.wizard(WIZARD_SCALE), WIDTH, HEIGHT);
    }

    /** A controller whose use cases only record what was asked, run straight away. */
    private RunMenuController controller() {
        RunTaskQueue tasks = new RunTaskQueue(command -> command.run(), busy -> {});
        return new RunMenuController(tasks,
                input -> requests.add(confirmOrNew(input.isReplacementConfirmed())),
                input -> requests.add("refresh"), input -> requests.add("continue"),
                () -> requests.add("exit"), () -> requests.add("cleanup"),
                () -> requests.add("retry"));
    }

    private static String confirmOrNew(boolean confirmed) {
        if (confirmed) {
            return "confirm";
        }
        return "new";
    }

    private static MenuPrompt prompt(MainMenuPanel menu) {
        for (Component child : menu.getComponents()) {
            if (child instanceof MenuPrompt) {
                return (MenuPrompt) child;
            }
        }
        throw new AssertionError("The menu has no prompt");
    }

    private static TitleMenuItem item(Container parent, String label) {
        for (Component child : parent.getComponents()) {
            if (child instanceof TitleMenuItem && label.equals(((TitleMenuItem) child).getText())) {
                return (TitleMenuItem) child;
            }
        }
        throw new AssertionError("No choice labelled " + label);
    }
}
