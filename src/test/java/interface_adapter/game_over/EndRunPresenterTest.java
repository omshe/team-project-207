package interface_adapter.game_over;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.end_run.EndRunOutputData;

/** Checks how an ended run's results are formatted and that the death screen is shown. */
class EndRunPresenterTest {
    private final RunResultsViewModel results = new RunResultsViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
    private final EndRunPresenter presenter = new EndRunPresenter(results, screens);

    @Test
    void formatsTheResultsAndShowsTheDeathScreen() {
        List<String> order = new ArrayList<>();
        results.addPropertyChangeListener(event -> order.add("results"));
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> order.add("screen"));

        presenter.prepareSuccessView(new EndRunOutputData(1230, 27, 5,
                Duration.ofSeconds(187)));

        RunResultsState state = results.getState();
        assertEquals("1,230", state.getScore());
        assertEquals("27", state.getEnemiesDefeated());
        assertEquals("3m 07s", state.getTimeSurvived());
        assertEquals("5", state.getWavesCleared());
        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
        assertEquals(List.of("results", "screen"), order,
                "the results are ready before the death screen appears");
    }

    @Test
    void formatsShortTimesInSecondsAndRoundsDown() {
        assertEquals("0s", EndRunPresenter.formatTime(Duration.ZERO));
        assertEquals("42s", EndRunPresenter.formatTime(Duration.ofMillis(42_999)));
        assertEquals("1m 00s", EndRunPresenter.formatTime(Duration.ofSeconds(60)));
        assertEquals("75m 03s", EndRunPresenter.formatTime(Duration.ofSeconds(75 * 60 + 3)));
    }

    @Test
    void showsDashesBeforeAnyRunEnds() {
        assertEquals("-", results.getState().getScore());
        assertEquals("-", results.getState().getTimeSurvived());
    }
}
