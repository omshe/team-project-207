package interface_adapter.main_menu;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import use_case.start_run.StartRunOutputBoundary;

/** Shows a started run by switching the window from the main menu to the arena. */
public class StartRunPresenter implements StartRunOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens where the active screen is stored; must not be null
     */
    public StartRunPresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.setActiveScreen(Screen.GAME);
    }
}
