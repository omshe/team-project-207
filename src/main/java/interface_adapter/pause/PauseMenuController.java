package interface_adapter.pause;

import use_case.pause_game.PauseGameInputBoundary;
import use_case.quit_game.QuitGameInputBoundary;
import use_case.resume_game.ResumeGameInputBoundary;

/** Turns the pause key and the pause menu's Resume and Quit choices into use-case requests. */
public class PauseMenuController {
    private final PauseGameInputBoundary pauseGame;
    private final ResumeGameInputBoundary resumeGame;
    private final QuitGameInputBoundary quitGame;

    /**
     * Creates the controller.
     *
     * @param pauseGame  the use case the pause key runs; must not be null
     * @param resumeGame the use case Resume runs; must not be null
     * @param quitGame   the use case Quit runs; must not be null
     */
    public PauseMenuController(PauseGameInputBoundary pauseGame,
                               ResumeGameInputBoundary resumeGame,
                               QuitGameInputBoundary quitGame) {
        this.pauseGame = pauseGame;
        this.resumeGame = resumeGame;
        this.quitGame = quitGame;
    }

    /** Pauses the run, as when the player presses the pause key in the arena. */
    public void pause() {
        pauseGame.execute();
    }

    /** Resumes the run, as when the player chooses Resume. */
    public void resume() {
        resumeGame.execute();
    }

    /** Quits the game, as when the player chooses Quit. */
    public void quit() {
        quitGame.execute();
    }
}
