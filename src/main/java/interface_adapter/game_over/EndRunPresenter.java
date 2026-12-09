package interface_adapter.game_over;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.time.Duration;
import java.util.Locale;
import use_case.end_run.EndRunOutputBoundary;
import use_case.end_run.EndRunOutputData;

/**
 * Shows an ended run: formats its results for the death screen (score with thousands
 * separators, time as minutes and seconds) and makes the death screen the active screen.
 */
public class EndRunPresenter implements EndRunOutputBoundary {
    private static final long SECONDS_PER_MINUTE = 60;

    private final RunResultsViewModel results;
    private final ScreenViewModel screens;

    /**
     * Creates the presenter.
     *
     * @param results where the formatted results are stored; must not be null
     * @param screens where the active screen is stored; must not be null
     */
    public EndRunPresenter(RunResultsViewModel results, ScreenViewModel screens) {
        this.results = results;
        this.screens = screens;
    }

    @Override
    public void prepareSuccessView(EndRunOutputData outputData) {
        results.setState(new RunResultsState(
                String.format(Locale.US, "%,d", outputData.getScore()),
                String.format(Locale.US, "%,d", outputData.getEnemiesDefeated()),
                formatTime(outputData.getTimeSurvived()),
                String.format(Locale.US, "%,d", outputData.getWavesCleared())));
        screens.setActiveScreen(Screen.GAME_OVER);
    }

    /**
     * Formats a time as whole minutes and seconds, rounding down: {@code "42s"} under a
     * minute, otherwise for example {@code "3m 07s"}.
     *
     * @param time the run time to format
     * @return the formatted time
     */
    static String formatTime(Duration time) {
        long totalSeconds = time.getSeconds();
        long minutes = totalSeconds / SECONDS_PER_MINUTE;
        long seconds = totalSeconds % SECONDS_PER_MINUTE;
        if (minutes == 0) {
            return seconds + "s";
        }
        return String.format(Locale.US, "%dm %02ds", minutes, seconds);
    }
}
