package interface_adapter.sound;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import use_case.cast_spell.ProjectileImpactOutputData;
import use_case.cast_spell.UpdateProjectilesOutputBoundary;
import use_case.cast_spell.UpdateProjectilesOutputData;

/**
 * Gives projectile hits a sound. It passes every tick on unchanged to the presenter that draws
 * the projectiles, then announces one impact per projectile type that hit an enemy that tick,
 * so three shards landing together sound once instead of three times as loud.
 */
public final class ImpactSoundPresenter implements UpdateProjectilesOutputBoundary {
    private final UpdateProjectilesOutputBoundary display;
    private final SoundViewModel sounds;

    /**
     * Creates the presenter.
     *
     * @param display the presenter that draws projectiles and impacts; must not be null
     * @param sounds  where impact sounds are announced; must not be null
     */
    public ImpactSoundPresenter(UpdateProjectilesOutputBoundary display, SoundViewModel sounds) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
    }

    @Override
    public void present(UpdateProjectilesOutputData outputData) {
        display.present(outputData);
        Set<String> impactTypes = new LinkedHashSet<>();
        for (ProjectileImpactOutputData impact : outputData.getImpacts()) {
            impactTypes.add(impact.getProjectileTypeId());
        }
        for (String projectileTypeId : impactTypes) {
            sounds.announce(SoundCue.of(SoundEvent.PROJECTILE_IMPACT, projectileTypeId));
        }
    }
}
