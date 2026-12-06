package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.update_game.UpdateGameOutputData;

/** Checks that ticks reach the display and that lost health sounds as a hurt or a defeat. */
class PlayerSoundPresenterTest {
    private static final int MAX_HEALTH = 10;

    private final List<UpdateGameOutputData> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final PlayerSoundPresenter presenter =
            new PlayerSoundPresenter(outputData -> displayed.add(outputData), recorder.sounds());

    private void tickWithHealth(int health) {
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, health, MAX_HEALTH,
                false));
    }

    @Test
    void firstTickOnlySetsTheStartingHealth() {
        tickWithHealth(3);

        assertEquals(1, displayed.size());
        assertEquals(List.of(), recorder.take());
    }

    @Test
    void lostHealthSoundsAsHurt() {
        tickWithHealth(MAX_HEALTH);
        tickWithHealth(MAX_HEALTH - 2);

        assertEquals(List.of(SoundCue.of(SoundEvent.PLAYER_HURT)), recorder.take());
    }

    @Test
    void healthReachingZeroSoundsAsDefeatOnce() {
        tickWithHealth(1);
        tickWithHealth(0);
        tickWithHealth(0);

        assertEquals(List.of(SoundCue.of(SoundEvent.PLAYER_DEFEATED)), recorder.take());
    }

    @Test
    void steadyOrRisingHealthIsSilent() {
        tickWithHealth(5);
        tickWithHealth(5);
        tickWithHealth(6);

        assertEquals(3, displayed.size());
        assertEquals(List.of(), recorder.take());
    }
}
