package interface_adapter.pause;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import use_case.resume_game.ResumeGameOutputBoundary;

/** Shows a resumed run by making the arena the active screen again. */
public class ResumeGamePresenter implements ResumeGameOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens where the active screen is stored; must not be null
     */
    public ResumeGamePresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.setActiveScreen(Screen.GAME);
    }
}
