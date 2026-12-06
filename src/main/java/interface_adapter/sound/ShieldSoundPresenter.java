package interface_adapter.sound;

import java.util.Objects;
import use_case.raise_shield.RaiseShieldOutputBoundary;
import use_case.raise_shield.RaiseShieldOutputData;

/**
 * Gives the player's shield its sounds. It passes every tick on unchanged to the presenter that
 * draws the shield, then announces the shield going up, and the shield blocking an attack.
 *
 * <p>The shield goes up when it was down on the last tick and is up now, including when a
 * broken shield comes straight back up because it is still held. A block is heard when a new
 * break starts, since the shield breaks exactly when it absorbs an attack. It starts out as a
 * new shield is: down and not broken.
 */
public final class ShieldSoundPresenter implements RaiseShieldOutputBoundary {
    private final RaiseShieldOutputBoundary display;
    private final SoundViewModel sounds;
    private boolean wasRaised;
    private int previousBrokenTicksLeft;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that draws the shield; must not be null
     * @param sounds  where the shield's sounds are announced; must not be null
     */
    public ShieldSoundPresenter(RaiseShieldOutputBoundary display, SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void present(RaiseShieldOutputData outputData) {
        display.present(outputData);
        if (outputData.getBrokenTicksLeft() > previousBrokenTicksLeft) {
            sounds.announce(SoundCue.of(SoundEvent.SHIELD_BLOCKED));
        }
        if (outputData.isRaised() && !wasRaised) {
            sounds.announce(SoundCue.of(SoundEvent.SHIELD_RAISED));
        }
        wasRaised = outputData.isRaised();
        previousBrokenTicksLeft = outputData.getBrokenTicksLeft();
    }
}
