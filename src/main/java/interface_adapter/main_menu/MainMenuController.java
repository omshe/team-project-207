package interface_adapter.main_menu;

import use_case.quit_game.QuitGameInputBoundary;
import use_case.read_tutorial.OpenTutorialInputBoundary;
import use_case.start_run.StartRunInputBoundary;

/** Turns the main menu's Play, Tutorial and Exit choices into use-case requests. */
public class MainMenuController {
    private final StartRunInputBoundary startRun;
    private final QuitGameInputBoundary quitGame;
    private final OpenTutorialInputBoundary openTutorial;

    /**
     * Creates the controller.
     *
     * @param startRun     the use case Play runs; must not be null
     * @param quitGame     the use case Exit runs; must not be null
     * @param openTutorial the use case Tutorial runs; must not be null
     */
    public MainMenuController(StartRunInputBoundary startRun, QuitGameInputBoundary quitGame,
                              OpenTutorialInputBoundary openTutorial) {
        this.startRun = startRun;
        this.quitGame = quitGame;
        this.openTutorial = openTutorial;
    }

    /** Starts a run, as when the player chooses Play. */
    public void play() {
        startRun.execute();
    }

    /** Opens the tutorial, as when the player chooses Tutorial. */
    public void tutorial() {
        openTutorial.execute();
    }

    /** Quits the game, as when the player chooses Exit. */
    public void exit() {
        quitGame.execute();
    }
}
