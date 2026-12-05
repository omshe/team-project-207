package interface_adapter.sound;

import java.util.Objects;
import use_case.update_game.UpdateGameOutputBoundary;
import use_case.update_game.UpdateGameOutputData;

/**
 * Gives the player's hits a sound. It passes every tick on unchanged to the presenter that draws
 * the player, then announces a hurt when the player's health dropped since the last tick, or
 * the player's defeat when it dropped to 0. The first tick only sets the starting health.
 */
public final class PlayerSoundPresenter implements UpdateGameOutputBoundary {
    private final UpdateGameOutputBoundary display;
    private final SoundViewModel sounds;
    private boolean seenTick;
    private int previousHealth;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that draws the player; must not be null
     * @param sounds  where the player's sounds are announced; must not be null
     */
    public PlayerSoundPresenter(UpdateGameOutputBoundary display, SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void present(UpdateGameOutputData outputData) {
        display.present(outputData);
        int health = outputData.getPlayerHealth();
        if (seenTick && health < previousHealth) {
            if (outputData.isPlayerDefeated()) {
                sounds.announce(SoundCue.of(SoundEvent.PLAYER_DEFEATED));
            } else {
                sounds.announce(SoundCue.of(SoundEvent.PLAYER_HURT));
            }
        }
        seenTick = true;
        previousHealth = health;
    }
}
