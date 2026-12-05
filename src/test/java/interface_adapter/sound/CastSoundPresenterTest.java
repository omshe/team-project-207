package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.CastSpellOutputData;

/** Checks that cast results still reach the display and sound as the cast spell or a fizzle. */
class CastSoundPresenterTest {
    private final List<Object> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final CastSoundPresenter presenter = new CastSoundPresenter(
            new CastSpellOutputBoundary() {
                @Override
                public void prepareSuccessView(CastSpellOutputData outputData) {
                    displayed.add(outputData);
                }

                @Override
                public void prepareFailView(String errorMessage) {
                    displayed.add(errorMessage);
                }
            }, recorder.sounds());

    @Test
    void successfulCastSoundsAsItsSpell() {
        CastSpellOutputData cast = new CastSpellOutputData("fireball", "Fireball");

        presenter.prepareSuccessView(cast);

        assertSame(cast, displayed.get(0));
        assertEquals(List.of(SoundCue.of(SoundEvent.SPELL_CAST, "fireball")), recorder.take());
    }

    @Test
    void refusedCastFizzles() {
        presenter.prepareFailView("No enemy is close enough to that aim point.");

        assertEquals(List.of("No enemy is close enough to that aim point."), displayed);
        assertEquals(List.of(SoundCue.of(SoundEvent.SPELL_FAILED)), recorder.take());
    }
}
