package interface_adapter.screen;

/**
 * The screens the game window can show, one at a time. A new screen is added here and
 * registered with the view that shows screens.
 */
public enum Screen {
    /** The title screen with the Play, Tutorial and Exit choices. */
    MAIN_MENU,
    /** How to cast each spell and how to block, opened from the main menu. */
    TUTORIAL,
    /** The arena where a run is played. The run only advances while this screen is active. */
    GAME,
    /** The pause menu, shown over the frozen arena. */
    PAUSED,
    /** Saving before exit, or a retry prompt after a failed exit. */
    PERSISTENCE,
    /** The death screen with the run's results, shown over the frozen arena once a run ends. */
    GAME_OVER
}
