package interface_adapter.drawing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.drawing.DrawingController.Event;
import interface_adapter.drawing.DrawingController.Surface;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor.Outcome;

/** Exercises races between recognition completion, a newer gesture and closing the game. */
class RecognitionPresenterTest {
    private final DrawingViewModel model = new DrawingViewModel();
    private final DrawingPresenter display = new DrawingPresenter(model, () -> 100);
    private final List<DrawingSubmission> submissions = new ArrayList<>();
    private final DrawingController input = new DrawingController(
            new DrawingCaptureInteractor(display, drawing -> submissions.add(drawing)));
    private final Deque<Runnable> events = new ArrayDeque<>();
    private final List<String> casts = new ArrayList<>();
    private final RecognitionPresenter recognition = new RecognitionPresenter(
            display, events::add, (spell, x, y) -> casts.add(spell + " " + x + " " + y));
    private final Surface surface = new Surface(80, 80, 1, 1, 10, 20, 1, 1);
    private long time;

    @Test
    void oldSuccessCastsOnceWithFrozenAimAndOldFailureLeavesNewInkAlone() {
        final DrawingSubmission first = submit();
        recognition.finish(first, Outcome.CAST, "fireball");
        recognition.finish(first, Outcome.CAST, "fireball");
        final DrawingSubmission second = submit();
        recognition.finish(second, Outcome.FAILED, "");
        input.dispatch(Event.ARM, surface, 0, 0, ++time);
        input.dispatch(Event.PRESS, surface, 5, 5, ++time);
        input.dispatch(Event.REFRESH, surface, 0, 0, ++time);
        drain();
        assertEquals(List.of("fireball 40.0 50.0"), casts);
        assertEquals("", model.state().message());
        assertEquals(1, model.state().live().size());
    }

    @Test
    void displaysDistinctOutcomesAndDropsPendingCastsOnClose() {
        recognition.finish(submit(), Outcome.UNAVAILABLE, "chain_lightning");
        drain();
        assertEquals("Recognized Chain Lightning. That spell isn't available yet.",
                model.state().message());
        recognition.finish(submit(), Outcome.REDRAW, "");
        drain();
        assertEquals("Couldn't recognize that drawing. Try again.", model.state().message());
        recognition.finish(submit(), Outcome.FAILED, "");
        drain();
        assertEquals("Spell recognition is unavailable. Try again.", model.state().message());
        recognition.finish(submit(), Outcome.CAST, "fireball");
        display.closeSession();
        drain();
        assertTrue(casts.isEmpty());
    }

    private DrawingSubmission submit() {
        input.dispatch(Event.ARM, surface, 0, 0, ++time);
        input.dispatch(Event.PRESS, surface, 20, 20, ++time);
        input.dispatch(Event.RELEASE, surface, 40, 40, ++time);
        input.dispatch(Event.SUBMIT, surface, 0, 0, ++time);
        return submissions.get(submissions.size() - 1);
    }

    private void drain() {
        while (!events.isEmpty()) {
            events.remove().run();
        }
    }
}
