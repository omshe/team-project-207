package interface_adapter.sound;

import java.util.Objects;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.CastSpellOutputData;

/**
 * Gives each cast result a sound. It passes every result on unchanged to the presenter that
 * draws it, then announces the cast spell, or a fizzle when the cast was refused.
 */
public final class CastSoundPresenter implements CastSpellOutputBoundary {
    private final CastSpellOutputBoundary display;
    private final SoundViewModel sounds;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that shows cast results; must not be null
     * @param sounds  where cast sounds are announced; must not be null
     */
    public CastSoundPresenter(CastSpellOutputBoundary display, SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void prepareSuccessView(CastSpellOutputData outputData) {
        display.prepareSuccessView(outputData);
        sounds.announce(SoundCue.of(SoundEvent.SPELL_CAST, outputData.getSpellId()));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        display.prepareFailView(errorMessage);
        sounds.announce(SoundCue.of(SoundEvent.SPELL_FAILED));
    }
}
