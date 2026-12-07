package view;

import interface_adapter.run.RunMenuController;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;

/** Displays the game window or an explanation when startup cannot finish. */
public class GameWindow extends JFrame {
    /**
     * Creates a fixed-size window containing the supplied content. Closing it ends the program.
     *
     * @param content view whose preferred size determines the window's content area
     */
    public GameWindow(JComponent content) {
        super("Spellbound");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        add(content);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Routes window-close requests through automatic saving; success disposes the window.
     * Install once before showing the window.
     *
     * @param controller receives exit and retry requests
     */
    public void installExitHandler(RunMenuController controller) {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                controller.exit();
            }
        });
    }

    /**
     * Shows a startup failure before a game window or loop is opened, on Swing's event thread.
     *
     * @param message explanation to display in the error dialog
     */
    public static void showStartupError(String message) {
        JOptionPane.showMessageDialog(
                null, message, "Cannot start Spellbound", JOptionPane.ERROR_MESSAGE);
    }
}
