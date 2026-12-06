package interface_adapter.cast_spell;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.CastSpellOutputData;
import use_case.cast_spell.MeteorImpactOutputData;
import use_case.cast_spell.MeteorShowerOutputData;
import use_case.cast_spell.ProjectileImpactOutputData;
import use_case.cast_spell.ProjectileOutputData;
import use_case.cast_spell.SpellPathOutputData;
import use_case.cast_spell.UpdateMeteorShowersOutputBoundary;
import use_case.cast_spell.UpdateMeteorShowersOutputData;
import use_case.cast_spell.UpdateProjectilesOutputBoundary;
import use_case.cast_spell.UpdateProjectilesOutputData;

/**
 * Converts casting results and simulation outputs into values for the view. An accepted cast
 * shows no message, since the spell itself and its sound show that it worked, and clears any
 * earlier refusal; a refused cast shows the reason.
 */
public final class CastSpellPresenter
        implements CastSpellOutputBoundary, UpdateProjectilesOutputBoundary,
        UpdateMeteorShowersOutputBoundary {
    private final CastSpellViewModel viewModel;

    /**
     * Creates a presenter shared by the launch and projectile simulation use cases.
     *
     * @param viewModel the destination for feedback and display values
     * @throws NullPointerException if viewModel is null
     */
    public CastSpellPresenter(CastSpellViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    /** {@inheritDoc} */
    @Override
    public void prepareSuccessView(CastSpellOutputData outputData) {
        List<SpellPathDisplayData> paths = new ArrayList<>();
        for (SpellPathOutputData path : outputData.getPaths()) {
            List<SpellPathDisplayData.Point> points = new ArrayList<>();
            for (SpellPathOutputData.Point point : path.getPoints()) {
                points.add(new SpellPathDisplayData.Point(point.getX(), point.getY()));
            }
            paths.add(new SpellPathDisplayData(path.getSpellId(), points));
        }
        viewModel.presentCast("", paths);
    }

    /** {@inheritDoc} */
    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setStatusMessage(errorMessage);
    }

    /** {@inheritDoc} */
    @Override
    public void present(UpdateProjectilesOutputData outputData) {
        List<ProjectileDisplayData> projectiles = new ArrayList<>();
        for (ProjectileOutputData projectile : outputData.getProjectiles()) {
            projectiles.add(new ProjectileDisplayData(
                    projectile.getSpellId(), projectile.getProjectileTypeId(),
                    projectile.getX() + projectile.getWidth() / 2.0,
                    projectile.getY() + projectile.getHeight() / 2.0,
                    projectile.getWidth(),
                    projectile.getHeight(),
                    Math.atan2(projectile.getVelocityY(), projectile.getVelocityX())));
        }

        List<ProjectileImpactDisplayData> impacts = new ArrayList<>();
        for (ProjectileImpactOutputData impact : outputData.getImpacts()) {
            impacts.add(new ProjectileImpactDisplayData(
                    impact.getSpellId(), impact.getProjectileTypeId(), impact.getX(),
                    impact.getY()));
        }

        viewModel.updateProjectiles(outputData.getTick(), projectiles, impacts);
    }

    /** {@inheritDoc} */
    @Override
    public void present(UpdateMeteorShowersOutputData outputData) {
        List<MeteorShowerDisplayData> showers = new ArrayList<>();
        for (MeteorShowerOutputData shower : outputData.getShowers()) {
            List<MeteorShowerDisplayData.Landing> landings = new ArrayList<>();
            for (MeteorShowerOutputData.Landing landing : shower.getLandings()) {
                landings.add(new MeteorShowerDisplayData.Landing(
                        landing.getX(), landing.getY(), landing.getDueTick()));
            }
            showers.add(new MeteorShowerDisplayData(shower.getCastId(), shower.getCenterX(),
                    shower.getCenterY(), shower.getRadius(), shower.getAgeTicks(), landings));
        }
        List<MeteorImpactDisplayData> impacts = new ArrayList<>();
        for (MeteorImpactOutputData impact : outputData.getImpacts()) {
            impacts.add(new MeteorImpactDisplayData(impact.getCastId(), impact.getX(),
                    impact.getY()));
        }
        viewModel.updateMeteorShowers(outputData.getTick(), showers, impacts);
    }
}
