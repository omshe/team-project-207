package interface_adapter.main_menu;

import use_case.quit_game.QuitGameInputBoundary;
import use_case.start_run.StartRunInputBoundary;

/** Turns the main menu's Play and Exit choices into use-case requests. */
public class MainMenuController {
    private final StartRunInputBoundary startRun;
    private final QuitGameInputBoundary quitGame;

    /**
     * Creates the controller.
     *
     * @param startRun the use case Play runs; must not be null
     * @param quitGame the use case Exit runs; must not be null
     */
    public MainMenuController(StartRunInputBoundary startRun, QuitGameInputBoundary quitGame) {
        this.startRun = startRun;
        this.quitGame = quitGame;
    }

    /** Starts a run, as when the player chooses Play. */
    public void play() {
        startRun.execute();
    }

    /** Quits the game, as when the player chooses Exit. */
    public void exit() {
        quitGame.execute();
    }
}
