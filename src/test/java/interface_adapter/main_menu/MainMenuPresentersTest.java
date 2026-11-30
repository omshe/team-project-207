package interface_adapter.main_menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the screen state each main menu presenter produces. */
class MainMenuPresentersTest {
    private ScreenViewModel screens;
    private final List<Object> shownScreens = new ArrayList<>();
    private int closeRequests;

    @BeforeEach
    void setUp() {
        screens = new ScreenViewModel(Screen.MAIN_MENU);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> shownScreens.add(event.getNewValue()));
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closeRequests++);
    }

    @Test
    void startedRunSwitchesToTheGameScreen() {
        new StartRunPresenter(screens).prepareSuccessView();

        assertEquals(Screen.GAME, screens.getActiveScreen());
        assertEquals(List.of(Screen.GAME), shownScreens);
        assertEquals(0, closeRequests);
    }

    @Test
    void quitAsksTheWindowToCloseAndKeepsTheMenuShowing() {
        new QuitGamePresenter(screens).prepareSuccessView();

        assertEquals(1, closeRequests);
        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        assertEquals(List.of(), shownScreens);
    }
}
