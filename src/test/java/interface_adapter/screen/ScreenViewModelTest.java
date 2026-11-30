package interface_adapter.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the screen view model's stored screen and its notifications. */
class ScreenViewModelTest {
    @Test
    void startsOnTheInitialScreenWithoutNotifying() {
        List<Object> shown = new ArrayList<>();
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> shown.add(event.getNewValue()));

        assertEquals(Screen.MAIN_MENU, screens.getActiveScreen());
        assertEquals(List.of(), shown);
    }

    @Test
    void notifiesEveryActivationEvenOfTheSameScreen() {
        List<Object> shown = new ArrayList<>();
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> shown.add(event.getNewValue()));

        screens.setActiveScreen(Screen.GAME);
        screens.setActiveScreen(Screen.GAME);

        assertEquals(List.of(Screen.GAME, Screen.GAME), shown);
    }

    @Test
    void removedListenersAreNoLongerNotified() {
        List<Object> closes = new ArrayList<>();
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        PropertyChangeListener listener = event -> closes.add(event.getNewValue());
        screens.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED, listener);

        screens.requestClose();
        screens.removePropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED, listener);
        screens.requestClose();

        assertEquals(List.of(Boolean.TRUE), closes);
    }
}
