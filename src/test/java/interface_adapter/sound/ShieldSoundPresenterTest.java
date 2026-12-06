package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.raise_shield.RaiseShieldOutputData;

/**
 * Checks that every shield tick reaches the display, that raising the shield sounds once, and
 * that a block sounds once as the shield breaks.
 */
class ShieldSoundPresenterTest {
    private static final int BREAK_TICKS = 300;
    private static final SoundCue RAISED = SoundCue.of(SoundEvent.SHIELD_RAISED);
    private static final SoundCue BLOCKED = SoundCue.of(SoundEvent.SHIELD_BLOCKED);

    private final List<RaiseShieldOutputData> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final ShieldSoundPresenter presenter =
            new ShieldSoundPresenter(outputData -> displayed.add(outputData), recorder.sounds());

    private static RaiseShieldOutputData lowered() {
        return new RaiseShieldOutputData(false, 0, BREAK_TICKS, false, 0);
    }

    private static RaiseShieldOutputData raised() {
        return new RaiseShieldOutputData(true, 0, BREAK_TICKS, false, 0);
    }

    private static RaiseShieldOutputData broken(int ticksLeft) {
        return new RaiseShieldOutputData(false, ticksLeft, BREAK_TICKS, true,
                BREAK_TICKS - ticksLeft);
    }

    @Test
    void everyTickReachesTheDisplay() {
        RaiseShieldOutputData tick = lowered();

        presenter.present(tick);

        assertSame(tick, displayed.get(0));
        assertEquals(List.of(), recorder.take());
    }

    @Test
    void raisingSoundsOnceWhileHeld() {
        presenter.present(lowered());
        presenter.present(raised());
        presenter.present(raised());
        presenter.present(raised());

        assertEquals(List.of(RAISED), recorder.take());
    }

    @Test
    void raisingAgainAfterLoweringSoundsAgain() {
        presenter.present(raised());
        presenter.present(lowered());
        presenter.present(raised());

        assertEquals(List.of(RAISED, RAISED), recorder.take());
    }

    @Test
    void blockSoundsOnceAsTheShieldBreaks() {
        presenter.present(raised());
        recorder.take();

        presenter.present(broken(BREAK_TICKS - 1));
        presenter.present(broken(BREAK_TICKS - 2));
        presenter.present(broken(BREAK_TICKS - 3));

        assertEquals(List.of(BLOCKED), recorder.take());
    }

    @Test
    void heldShieldSoundsAsItComesBackUpAfterItsBreak() {
        presenter.present(broken(2));
        recorder.take();

        presenter.present(broken(1));
        presenter.present(raised());

        assertEquals(List.of(RAISED), recorder.take());
    }
}
