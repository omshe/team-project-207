package interface_adapter.pause;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the screen each pause presenter makes active. */
class PausePresentersTest {
    private ScreenViewModel screens;
    private final List<Object> shownScreens = new ArrayList<>();

    @BeforeEach
    void setUp() {
        screens = new ScreenViewModel(Screen.GAME);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> shownScreens.add(event.getNewValue()));
    }

    @Test
    void pausedRunShowsThePauseMenu() {
        new PauseGamePresenter(screens).prepareSuccessView();

        assertEquals(Screen.PAUSED, screens.getActiveScreen());
        assertEquals(List.of(Screen.PAUSED), shownScreens);
    }

    @Test
    void resumedRunShowsTheArenaAgain() {
        new PauseGamePresenter(screens).prepareSuccessView();
        new ResumeGamePresenter(screens).prepareSuccessView();

        assertEquals(Screen.GAME, screens.getActiveScreen());
        assertEquals(List.of(Screen.PAUSED, Screen.GAME), shownScreens);
    }
}
