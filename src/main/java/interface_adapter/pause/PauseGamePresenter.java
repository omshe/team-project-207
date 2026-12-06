package interface_adapter.pause;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import use_case.pause_game.PauseGameOutputBoundary;

/** Shows a paused run by making the pause menu the active screen. */
public class PauseGamePresenter implements PauseGameOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens where the active screen is stored; must not be null
     */
    public PauseGamePresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.setActiveScreen(Screen.PAUSED);
    }
}
