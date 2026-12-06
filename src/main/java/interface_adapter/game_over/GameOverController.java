package interface_adapter.game_over;

import use_case.quit_game.QuitGameInputBoundary;
import use_case.save_run_card.SaveRunCardInputBoundary;
import use_case.save_run_card.SaveRunCardInputData;

/** Turns the death screen's Save Run Card and Quit choices into use-case requests. */
public class GameOverController {
    private final SaveRunCardInputBoundary saveRunCard;
    private final QuitGameInputBoundary quitGame;

    /**
     * Creates the controller.
     *
     * @param saveRunCard the use case Save Run Card runs; must not be null
     * @param quitGame    the use case Quit runs; must not be null
     */
    public GameOverController(SaveRunCardInputBoundary saveRunCard,
                              QuitGameInputBoundary quitGame) {
        this.saveRunCard = saveRunCard;
        this.quitGame = quitGame;
    }

    /**
     * Saves the run card to the destination the player chose. This waits for the network and
     * the disk, so call it away from Swing's thread.
     *
     * @param destination    path of the PNG file to write; must not be null or blank
     * @param backgroundJpeg the dungeon picture for the card, JPEG-encoded; must not be empty
     */
    public void saveRunCard(String destination, byte[] backgroundJpeg) {
        saveRunCard.execute(new SaveRunCardInputData(destination, backgroundJpeg));
    }

    /** Quits the game, as when the player chooses Quit. */
    public void quit() {
        quitGame.execute();
    }
}
