package interface_adapter.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the screen each tutorial presenter makes active. */
class TutorialPresentersTest {
    private ScreenViewModel screens;
    private final List<Object> shownScreens = new ArrayList<>();

    @BeforeEach
    void setUp() {
        screens = new ScreenViewModel(Screen.MAIN_MENU);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> shownScreens.add(event.getNewValue()));
    }

    @Test
    void openTutorialReplacesTheMainMenu() {
        new OpenTutorialPresenter(screens).prepareSuccessView();

        assertEquals(Screen.TUTORIAL, screens.getActiveScreen());
        assertEquals(List.of(Screen.TUTORIAL), shownScreens);
    }

    @Test
    void closedTutorialShowsTheMainMenuAgain() {
        new OpenTutorialPresenter(screens).prepareSuccessView();
        new CloseTutorialPresenter(screens).prepareSuccessView();

        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        assertEquals(List.of(Screen.TUTORIAL, Screen.MAIN_MENU), shownScreens);
    }
}
