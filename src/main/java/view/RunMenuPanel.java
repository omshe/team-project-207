package view;

import interface_adapter.load_run.LoadRunState;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuState;
import interface_adapter.run.RunMenuViewModel;
import java.awt.BorderLayout;
import javax.swing.JPanel;

/**
 * Adds saved-run controls to the title menu. Continue sits between New Run and Exit, with the
 * saved run's wave, health and playtime underneath, and fades when there is nothing to
 * continue. Check save again appears only after a save failed to load. Replacing a saved run
 * is confirmed in a prompt over the menu, and progress or errors show on the menu's status
 * line.
 */
public final class RunMenuPanel extends JPanel {
    /** Label of the choice that continues the saved run. */
    public static final String CONTINUE_LABEL = "Continue";
    /** Label of the choice that checks the save again after it failed to load. */
    public static final String CHECK_LABEL = "Check save again";
    /** Label of the prompt answer that replaces the saved run with a new one. */
    public static final String CONFIRM_LABEL = "Replace saved run";
    /** Label of the prompt answer that keeps the saved run. */
    public static final String CANCEL_LABEL = "Cancel";

    private static final String SEPARATOR = "  ·  ";

    private final MainMenuPanel menu;
    private final RunMenuViewModel model;
    private final LoadRunViewModel saved;
    private final TitleMenuItem continueChoice;
    private final TitleMenuItem checkChoice;
    private final MenuPrompt prompt;

    /**
     * Adds saved-run controls to the title menu.
     *
     * @param menu       the title menu, which this panel shows
     * @param controller persistence actions
     * @param model      persistence prompts updated on the UI thread
     * @param saved      saved-progress display values updated on the UI thread
     */
    public RunMenuPanel(MainMenuPanel menu, RunMenuController controller,
                        RunMenuViewModel model, LoadRunViewModel saved) {
        super(new BorderLayout());
        this.menu = menu;
        this.model = model;
        this.saved = saved;
        setPreferredSize(menu.getPreferredSize());
        continueChoice = menu.addChoice(CONTINUE_LABEL, () -> controller.continueRun());
        checkChoice = menu.addChoice(CHECK_LABEL, () -> controller.refresh());
        prompt = menu.addPrompt(CONFIRM_LABEL, () -> controller.confirmNewRun(), CANCEL_LABEL,
                () -> controller.refresh());
        add(menu, BorderLayout.CENTER);
        model.addPropertyChangeListener(event -> refreshDisplay());
        saved.addPropertyChangeListener(event -> refreshDisplay());
        refreshDisplay();
    }

    @Override
    public boolean requestFocusInWindow() {
        return menu.requestFocusInWindow();
    }

    /**
     * Returns the text shown under Continue for a saved run.
     *
     * @param load the saved run's display values
     * @return for example {@code "Wave 4 · 7 HP · 0:03:12"} when a run is available, otherwise
     *     the load's message (empty before the first check)
     */
    static String savedRunDetail(LoadRunState load) {
        if (!load.isAvailable()) {
            return load.getMessage();
        }
        return "Wave " + load.getWaveNumber() + SEPARATOR + load.getHealth() + " HP"
                + SEPARATOR + load.getElapsedTime();
    }

    private void refreshDisplay() {
        RunMenuState state = model.getState();
        LoadRunState load = saved.getState();
        boolean available = !model.isBusy() && !state.isConfirmation();
        continueChoice.setEnabled(available && load.isAvailable());
        continueChoice.setDetail(savedRunDetail(load), load.isFailed());
        checkChoice.setVisible(load.isFailed());
        checkChoice.setEnabled(available);
        boolean wasAsking = prompt.isVisible();
        if (state.isConfirmation()) {
            prompt.open(state.getMessage());
            prompt.setAnswersEnabled(!model.isBusy());
            menu.setStatus("", false);
        } else {
            prompt.close();
            menu.setStatus(state.getMessage(), false);
        }
        // After the menu's own choices, so the highlight settles on one that can be picked.
        menu.setActionsEnabled(available);
        if (wasAsking && !prompt.isVisible() && isShowing()) {
            menu.requestFocusInWindow();
        }
    }
}
