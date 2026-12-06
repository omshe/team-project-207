package interface_adapter.tutorial;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import use_case.read_tutorial.CloseTutorialOutputBoundary;

/** Shows the closed tutorial by making the main menu the active screen again. */
public class CloseTutorialPresenter implements CloseTutorialOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens where the active screen is stored; must not be null
     */
    public CloseTutorialPresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.setActiveScreen(Screen.MAIN_MENU);
    }
}
