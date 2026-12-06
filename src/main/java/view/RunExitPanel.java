package view;

import interface_adapter.run.RunMenuController;
import interface_adapter.run.RunMenuViewModel;
import java.awt.GridBagLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shows placeholder save progress and a retry button while gameplay remains frozen. */
public final class RunExitPanel extends JPanel {
    /**
     * Creates the exit progress view.
     *
     * @param controller receives retry requests
     * @param model persistence prompts updated on the UI thread
     */
    public RunExitPanel(RunMenuController controller, RunMenuViewModel model) {
        super(new GridBagLayout());
        JPanel content = new JPanel();
        JLabel message = new JLabel();
        JButton retry = new JButton("Retry save and exit");
        retry.addActionListener(event -> controller.exit());
        content.add(message);
        content.add(retry);
        add(content);
        Runnable refresh = () -> {
            message.setText(model.getState().getMessage());
            retry.setVisible(model.getState().isExitRetry());
            retry.setEnabled(!model.isBusy());
        };
        model.addPropertyChangeListener(event -> refresh.run());
        refresh.run();
    }
}
