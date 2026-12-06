package interface_adapter.tutorial;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import use_case.read_tutorial.OpenTutorialOutputBoundary;

/** Shows the open tutorial by making it the active screen in place of the main menu. */
public class OpenTutorialPresenter implements OpenTutorialOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens where the active screen is stored; must not be null
     */
    public OpenTutorialPresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.setActiveScreen(Screen.TUTORIAL);
    }
}
