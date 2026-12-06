package view;

import java.awt.Component;
import java.io.File;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Asks where to save the run card with a save dialog that suggests {@value #SUGGESTED_NAME}.
 * A name without {@code .png} gets it added. If the file exists, the player is asked whether to
 * replace it: No goes back to the dialog, and Cancel gives up. The dialog remembers the last
 * folder used.
 */
public class SwingRunCardDestinationChooser implements RunCardDestinationChooser {
    /** The file name the dialog suggests. */
    public static final String SUGGESTED_NAME = "dungeon-run.png";

    private static final String EXTENSION = ".png";

    private final JFileChooser fileChooser = new JFileChooser();

    /** Creates the chooser, starting in the player's default folder. */
    public SwingRunCardDestinationChooser() {
        fileChooser.setDialogTitle("Save Run Card");
        fileChooser.setFileFilter(new FileNameExtensionFilter("PNG images", "png"));
    }

    @Override
    public String chooseDestination(Component parent) {
        fileChooser.setSelectedFile(new File(fileChooser.getCurrentDirectory(), SUGGESTED_NAME));
        while (true) {
            if (fileChooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
                return null;
            }
            File file = withPngExtension(fileChooser.getSelectedFile());
            if (!file.exists()) {
                return file.getAbsolutePath();
            }
            int answer = JOptionPane.showConfirmDialog(parent,
                    file.getName() + " already exists. Do you want to replace it?",
                    "Replace file?", JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                return file.getAbsolutePath();
            }
            if (answer != JOptionPane.NO_OPTION) {
                return null;
            }
            fileChooser.setSelectedFile(file);
        }
    }

    /**
     * Adds {@code .png} to a file name that does not already end with it, in any letter case.
     *
     * @param file the file the player chose
     * @return the same file if its name ends with {@code .png}, otherwise one with the
     *     extension added in the same folder
     */
    static File withPngExtension(File file) {
        if (file.getName().toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + EXTENSION);
    }
}
