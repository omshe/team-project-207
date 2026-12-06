package view;

import java.awt.Component;

/** Asks the player where to save the run card. */
public interface RunCardDestinationChooser {
    /**
     * Asks the player for a destination, confirming before an existing file would be replaced.
     * Call it on Swing's thread; it waits until the player answers.
     *
     * @param parent the component the question belongs to, used to place any dialog
     * @return the absolute path of the PNG file to write, or {@code null} if the player
     *     cancelled or declined to replace an existing file without choosing another
     */
    String chooseDestination(Component parent);
}
