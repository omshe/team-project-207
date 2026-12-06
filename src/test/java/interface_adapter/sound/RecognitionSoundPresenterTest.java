package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.RecognitionInteractor.Outcome;

/** Checks that a drawing which does not become a spell fizzles audibly, and a cast does not. */
class RecognitionSoundPresenterTest {
    private final List<String> shown = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final RecognitionSoundPresenter presenter = new RecognitionSoundPresenter(
            (drawing, outcome, spell) -> shown.add(outcome + " " + spell), recorder.sounds());

    @Test
    void everyResultStillReachesTheDisplay() {
        presenter.finish(null, Outcome.CAST, "fireball");
        presenter.finish(null, Outcome.REDRAW, "");

        assertEquals(List.of("CAST fireball", "REDRAW "), shown);
    }

    @Test
    void recognizedSpellMakesNoSoundHere() {
        presenter.finish(null, Outcome.CAST, "fireball");

        assertTrue(recorder.take().isEmpty());
    }

    @Test
    void everyFailureFizzles() {
        for (Outcome outcome : List.of(Outcome.REDRAW, Outcome.UNAVAILABLE, Outcome.FAILED)) {
            presenter.finish(null, outcome, "");

            assertEquals(List.of(SoundCue.of(SoundEvent.SPELL_FAILED)), recorder.take(),
                    outcome.toString());
        }
    }
}
