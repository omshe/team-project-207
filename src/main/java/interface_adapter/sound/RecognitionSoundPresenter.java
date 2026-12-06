package interface_adapter.sound;

import java.util.Objects;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor;

/**
 * Gives a drawing that does not become a spell its sound. It passes every recognition result on
 * unchanged to the presenter that shows it, then announces {@link SoundEvent#SPELL_FAILED} for
 * every result but a cast, so a drawing that is not recognized fizzles as audibly as a refused
 * cast. A recognized spell is heard when its cast is accepted, not here.
 *
 * <p>Results arrive on the recognition worker thread, and the cue is announced on that thread.
 */
public final class RecognitionSoundPresenter implements RecognitionInteractor.Output {
    private final RecognitionInteractor.Output display;
    private final SoundViewModel sounds;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that shows recognition results; must not be null
     * @param sounds  where the fizzle is announced; must not be null
     * @throws NullPointerException if either argument is null
     */
    public RecognitionSoundPresenter(RecognitionInteractor.Output display,
                                     SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void finish(DrawingSubmission drawing, RecognitionInteractor.Outcome outcome,
                       String spell) {
        display.finish(drawing, outcome, spell);
        if (outcome != RecognitionInteractor.Outcome.CAST) {
            sounds.announce(SoundCue.of(SoundEvent.SPELL_FAILED));
        }
    }
}
