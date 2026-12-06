package interface_adapter.load_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.load_run.LoadRunOutputData;

/** Checks Continue availability, time formatting, and failure recovery without Swing. */
class LoadRunPresenterTest {
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 42;
    private static final long SAVED_MILLIS = 3723987;
    private static final int TWO_NOTIFICATIONS = 2;

    private final LoadRunViewModel viewModel = new LoadRunViewModel();
    private final LoadRunPresenter presenter = new LoadRunPresenter(viewModel);
    private final LoadRunOutputData output =
            new LoadRunOutputData("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);

    @Test
    void startsUnavailableWithoutSavedValuesOrMessage() {
        assertUnavailable();
        assertEquals("", viewModel.getState().getMessage());
        assertFalse(viewModel.getState().isFailed());
    }

    @Test
    void publishesCompleteProgressBeforeNotifyingObservers() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> {
            assertSame(viewModel.getState(), event.getNewValue());
            assertTrue(viewModel.getState().isAvailable());
            events.add(event);
        });

        presenter.prepareSuccessView(output);

        assertEquals(SAVED_WAVE, viewModel.getState().getWaveNumber());
        assertEquals(SAVED_HEALTH, viewModel.getState().getHealth());
        assertEquals("1:02:03", viewModel.getState().getElapsedTime());
        assertEquals("", viewModel.getState().getMessage());
        assertEquals(1, events.size());
        assertEquals("state", events.get(0).getPropertyName());
        assertSame(viewModel, events.get(0).getSource());
        assertEquals(SAVED_MILLIS, output.getElapsedMillis());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0:00:00",
            "999, 0:00:00",
            "59999, 0:00:59",
            "60000, 0:01:00",
            "3600000, 1:00:00",
            "90061000, 25:01:01"
    })
    void formatsWholeSecondsWithoutWrappingHoursAtOneDay(long millis, String expected) {
        presenter.prepareSuccessView(new LoadRunOutputData("run-1", SAVED_WAVE,
                SAVED_HEALTH, millis));

        assertEquals(expected, viewModel.getState().getElapsedTime());
    }

    @Test
    void clearsPreviouslyAvailableProgressWhenSaveDisappears() {
        presenter.prepareSuccessView(output);
        final LoadRunState previous = viewModel.getState();

        presenter.prepareUnavailableView();

        assertUnavailable();
        assertEquals("No unfinished run is available.", viewModel.getState().getMessage());
        assertFalse(viewModel.getState().isFailed(), "a missing save is not a failure");
        assertTrue(previous.isAvailable());
        assertEquals(SAVED_HEALTH, previous.getHealth());
    }

    @Test
    void clearsPreviouslyAvailableProgressOnFailureAndRecoversAfterRetry() {
        presenter.prepareSuccessView(output);

        presenter.prepareFailView("Saved progress is unreadable.");

        assertUnavailable();
        assertEquals("Unable to load progress: Saved progress is unreadable.",
                viewModel.getState().getMessage());
        assertTrue(viewModel.getState().isFailed());

        presenter.prepareSuccessView(output);

        assertTrue(viewModel.getState().isAvailable());
        assertFalse(viewModel.getState().isFailed());
        assertEquals("", viewModel.getState().getMessage());
        assertEquals(SAVED_WAVE, viewModel.getState().getWaveNumber());
    }

    @Test
    void notifiesRepeatedFailuresAndStopsNotifyingRemovedListeners() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        PropertyChangeListener listener = event -> events.add(event);
        viewModel.addPropertyChangeListener(listener);

        presenter.prepareFailView("Storage unavailable.");
        presenter.prepareFailView("Storage unavailable.");
        viewModel.removePropertyChangeListener(listener);
        presenter.prepareUnavailableView();

        assertEquals(TWO_NOTIFICATIONS, events.size());
        assertEquals("No unfinished run is available.", viewModel.getState().getMessage());
    }

    private void assertUnavailable() {
        assertFalse(viewModel.getState().isAvailable());
        assertEquals(0, viewModel.getState().getWaveNumber());
        assertEquals(0, viewModel.getState().getHealth());
        assertEquals("", viewModel.getState().getElapsedTime());
    }
}
