package view;

import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuViewModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shows defeated-save cleanup errors alongside the game's existing result presentation. */
public final class RunCleanupPanel extends JPanel {
    /**
     * Creates a cleanup error strip, hidden after successful removal.
     *
     * @param controller receives retry and exit requests
     * @param model cleanup feedback updated on the UI thread
     */
    public RunCleanupPanel(RunMenuController controller, RunMenuViewModel model) {
        JLabel message = new JLabel();
        JButton retry = new JButton("Retry clearing old save");
        JButton exit = new JButton("Quit");
        retry.addActionListener(event -> controller.retryCleanup());
        exit.addActionListener(event -> controller.exit());
        add(message);
        add(retry);
        add(exit);
        Runnable refresh = () -> {
            message.setText(model.getCleanupMessage());
            retry.setEnabled(!model.isBusy());
            exit.setEnabled(!model.isBusy());
            setVisible(!model.getCleanupMessage().isEmpty());
        };
        model.addPropertyChangeListener(event -> refresh.run());
        refresh.run();
    }
}
