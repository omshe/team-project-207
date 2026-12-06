package interface_adapter.sound;

import java.util.Objects;
import use_case.cast_spell.UpdateMeteorShowersOutputBoundary;
import use_case.cast_spell.UpdateMeteorShowersOutputData;

/**
 * Gives meteor strikes a sound. It passes every tick on unchanged to the presenter that draws
 * the showers, then announces one meteor impact if any meteor landed that tick, so two meteors
 * landing together sound once instead of twice as loud.
 */
public final class MeteorSoundPresenter implements UpdateMeteorShowersOutputBoundary {
    private final UpdateMeteorShowersOutputBoundary display;
    private final SoundViewModel sounds;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that draws meteor showers and impacts; must not be null
     * @param sounds  where impact sounds are announced; must not be null
     */
    public MeteorSoundPresenter(UpdateMeteorShowersOutputBoundary display,
                                SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void present(UpdateMeteorShowersOutputData outputData) {
        display.present(outputData);
        if (!outputData.getImpacts().isEmpty()) {
            sounds.announce(SoundCue.of(SoundEvent.METEOR_IMPACT));
        }
    }
}
