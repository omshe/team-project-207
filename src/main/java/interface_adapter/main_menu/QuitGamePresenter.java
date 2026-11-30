package interface_adapter.main_menu;

import interface_adapter.screen.ScreenViewModel;
import use_case.quit_game.QuitGameOutputBoundary;

/** Shows a quit by asking the view to close the game window. */
public class QuitGamePresenter implements QuitGameOutputBoundary {
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param screens the view model the window listens to; must not be null
     */
    public QuitGamePresenter(ScreenViewModel screens) {
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView() {
        screens.requestClose();
    }
}
