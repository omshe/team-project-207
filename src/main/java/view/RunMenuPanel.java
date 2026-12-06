package view;

import interface_adapter.load_run.LoadRunState;
import interface_adapter.load_run.LoadRunViewModel;
import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuState;
import interface_adapter.run.RunMenuViewModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Adds placeholder continuation and replacement controls beneath the existing title menu. */
public final class RunMenuPanel extends JPanel {
    private final MainMenuPanel menu;
    private final RunMenuViewModel model;
    private final LoadRunViewModel saved;
    private final JLabel status = new JLabel();
    private final JLabel progress = new JLabel();
    private final JButton continueButton = new JButton("Continue");
    private final JButton refresh = new JButton("Check save again");
    private final JButton confirm = new JButton("Replace saved run");
    private final JButton cancel = new JButton("Cancel");

    /**
     * Wraps the title menu with saved-progress controls.
     *
     * @param menu existing Play and Exit presentation
     * @param controller persistence actions
     * @param model persistence prompts updated on the UI thread
     * @param saved saved-progress display values updated on the UI thread
     */
    public RunMenuPanel(MainMenuPanel menu, RunMenuController controller,
                        RunMenuViewModel model, LoadRunViewModel saved) {
        super(new BorderLayout());
        this.menu = menu;
        this.model = model;
        this.saved = saved;
        setPreferredSize(menu.getPreferredSize());
        final JPanel details = new JPanel(new GridLayout(0, 1));
        JPanel buttons = new JPanel();
        buttons.add(continueButton);
        buttons.add(refresh);
        buttons.add(confirm);
        buttons.add(cancel);
        details.add(progress);
        details.add(status);
        details.add(buttons);
        add(menu, BorderLayout.CENTER);
        add(details, BorderLayout.SOUTH);
        continueButton.addActionListener(event -> controller.continueRun());
        refresh.addActionListener(event -> controller.refresh());
        confirm.addActionListener(event -> controller.confirmNewRun());
        cancel.addActionListener(event -> controller.refresh());
        model.addPropertyChangeListener(event -> refreshDisplay());
        saved.addPropertyChangeListener(event -> refreshDisplay());
        refreshDisplay();
    }

    @Override
    public boolean requestFocusInWindow() {
        return menu.requestFocusInWindow();
    }

    private void refreshDisplay() {
        RunMenuState state = model.getState();
        LoadRunState load = saved.getState();
        boolean available = !model.isBusy() && !state.isConfirmation();
        menu.setActionsEnabled(available);
        continueButton.setEnabled(available && load.isAvailable());
        refresh.setEnabled(available);
        confirm.setVisible(state.isConfirmation());
        cancel.setVisible(state.isConfirmation());
        confirm.setEnabled(!model.isBusy());
        cancel.setEnabled(!model.isBusy());
        status.setText(state.getMessage());
        if (load.isAvailable()) {
            progress.setText("Saved wave " + load.getWaveNumber() + " | Health "
                    + load.getHealth() + " | Playtime " + load.getElapsedTime());
        } else {
            progress.setText(load.getMessage());
        }
    }
}
