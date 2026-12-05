package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.ProjectileImpactOutputData;
import use_case.cast_spell.UpdateProjectilesOutputData;

/** Checks that each tick reaches the display and sounds once per projectile type that hit. */
class ImpactSoundPresenterTest {
    private final List<UpdateProjectilesOutputData> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final ImpactSoundPresenter presenter =
            new ImpactSoundPresenter(outputData -> displayed.add(outputData), recorder.sounds());

    private static ProjectileImpactOutputData impact(String projectileTypeId) {
        return new ProjectileImpactOutputData("crystal_burst", projectileTypeId, 10, 20);
    }

    @Test
    void tickWithoutImpactsIsSilent() {
        UpdateProjectilesOutputData tick = new UpdateProjectilesOutputData(1, List.of(),
                List.of());

        presenter.present(tick);

        assertSame(tick, displayed.get(0));
        assertEquals(List.of(), recorder.take());
    }

    @Test
    void impactsSoundOncePerProjectileType() {
        presenter.present(new UpdateProjectilesOutputData(2, List.of(), List.of(
                impact("crystal_core"), impact("crystal_shard"), impact("crystal_shard"),
                impact("crystal_shard"))));

        assertEquals(List.of(
                SoundCue.of(SoundEvent.PROJECTILE_IMPACT, "crystal_core"),
                SoundCue.of(SoundEvent.PROJECTILE_IMPACT, "crystal_shard")), recorder.take());
    }
}
