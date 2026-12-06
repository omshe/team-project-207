package interface_adapter.game_over;

import use_case.end_run.EndRunInputBoundary;

/** Runs the End a Run use case once per tick of the game loop. */
public class EndRunController {
    private final EndRunInputBoundary endRun;

    /**
     * Creates the controller.
     *
     * @param endRun the use case to run each tick; must not be null
     */
    public EndRunController(EndRunInputBoundary endRun) {
        this.endRun = endRun;
    }

    /** Handles one tick of the run: times it, and ends it if the player has fallen. */
    public void tick() {
        endRun.execute();
    }
}
