package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.MeteorImpactOutputData;
import use_case.cast_spell.UpdateMeteorShowersOutputData;

/** Checks that each tick reaches the display and sounds once when any meteor landed. */
class MeteorSoundPresenterTest {
    private final List<UpdateMeteorShowersOutputData> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final MeteorSoundPresenter presenter =
            new MeteorSoundPresenter(outputData -> displayed.add(outputData), recorder.sounds());

    private static MeteorImpactOutputData impact(double x) {
        return new MeteorImpactOutputData(0, x, 20);
    }

    @Test
    void tickWithoutImpactsStillReachesTheDisplayButIsSilent() {
        UpdateMeteorShowersOutputData tick = new UpdateMeteorShowersOutputData(1, List.of(),
                List.of());

        presenter.present(tick);

        assertSame(tick, displayed.get(0));
        assertEquals(List.of(), recorder.take());
    }

    @Test
    void meteorsLandingTogetherSoundOnce() {
        presenter.present(new UpdateMeteorShowersOutputData(2, List.of(),
                List.of(impact(10), impact(30))));

        assertEquals(List.of(SoundCue.of(SoundEvent.METEOR_IMPACT)), recorder.take());
    }

    @Test
    void eachTickWithImpactsSoundsAgain() {
        presenter.present(new UpdateMeteorShowersOutputData(3, List.of(), List.of(impact(10))));
        presenter.present(new UpdateMeteorShowersOutputData(4, List.of(), List.of(impact(30))));

        assertEquals(List.of(SoundCue.of(SoundEvent.METEOR_IMPACT),
                SoundCue.of(SoundEvent.METEOR_IMPACT)), recorder.take());
    }
}
