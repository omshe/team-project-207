package interface_adapter.save_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.save_run.SaveRunOutputData;

/** Checks save status, failure recovery, and observer notifications without Swing. */
class SaveRunPresenterTest {
    private static final int SAVED_WAVE = 7;
    private static final int TWO_NOTIFICATIONS = 2;

    private final SaveRunViewModel viewModel = new SaveRunViewModel();
    private final SaveRunPresenter presenter = new SaveRunPresenter(viewModel);

    @Test
    void startsWithoutSuccessOrMessage() {
        assertFalse(viewModel.getState().isSaved());
        assertEquals("", viewModel.getState().getMessage());
    }

    @Test
    void publishesCompleteSuccessBeforeNotifyingObservers() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> {
            assertSame(viewModel.getState(), event.getNewValue());
            assertTrue(viewModel.getState().isSaved());
            events.add(event);
        });

        presenter.prepareSuccessView(new SaveRunOutputData("run-1", SAVED_WAVE));

        assertEquals("Saved wave 7.", viewModel.getState().getMessage());
        assertEquals(1, events.size());
        assertEquals("state", events.get(0).getPropertyName());
        assertSame(viewModel, events.get(0).getSource());
    }

    @Test
    void clearsEarlierSuccessOnFailureAndReplacesErrorAfterRetry() {
        presenter.prepareSuccessView(new SaveRunOutputData("run-1", SAVED_WAVE));
        final SaveRunState previous = viewModel.getState();

        presenter.prepareFailView("Storage unavailable.");

        assertFalse(viewModel.getState().isSaved());
        assertEquals("Unable to save progress: Storage unavailable.",
                viewModel.getState().getMessage());
        assertTrue(previous.isSaved());

        presenter.prepareSuccessView(new SaveRunOutputData("run-1", SAVED_WAVE));

        assertTrue(viewModel.getState().isSaved());
        assertEquals("Saved wave 7.", viewModel.getState().getMessage());
    }

    @Test
    void notifiesRepeatedFailuresAndStopsNotifyingRemovedListeners() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        PropertyChangeListener listener = event -> events.add(event);
        viewModel.addPropertyChangeListener(listener);

        presenter.prepareFailView("Storage unavailable.");
        presenter.prepareFailView("Storage unavailable.");
        viewModel.removePropertyChangeListener(listener);
        presenter.prepareSuccessView(new SaveRunOutputData("run-1", SAVED_WAVE));

        assertEquals(TWO_NOTIFICATIONS, events.size());
        assertTrue(viewModel.getState().isSaved());
    }
}
