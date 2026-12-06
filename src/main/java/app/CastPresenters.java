package app;

import java.util.Objects;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.UpdateMeteorShowersOutputBoundary;
import use_case.cast_spell.UpdateProjectilesOutputBoundary;

/**
 * The three presenters one run's casting reports to: cast results, each tick's projectiles, and
 * each tick's meteor showers. They may be one object or a chain that adds sound to the drawing.
 */
final class CastPresenters {
    private final CastSpellOutputBoundary casts;
    private final UpdateProjectilesOutputBoundary projectiles;
    private final UpdateMeteorShowersOutputBoundary meteorShowers;

    /**
     * Groups the presenters.
     *
     * @param casts         receives every accepted or refused cast; must not be null
     * @param projectiles   receives each tick's projectiles and impacts; must not be null
     * @param meteorShowers receives each tick's meteor showers and impacts; must not be null
     */
    CastPresenters(CastSpellOutputBoundary casts, UpdateProjectilesOutputBoundary projectiles,
                   UpdateMeteorShowersOutputBoundary meteorShowers) {
        this.casts = Objects.requireNonNull(casts);
        this.projectiles = Objects.requireNonNull(projectiles);
        this.meteorShowers = Objects.requireNonNull(meteorShowers);
    }

    CastSpellOutputBoundary getCasts() {
        return casts;
    }

    UpdateProjectilesOutputBoundary getProjectiles() {
        return projectiles;
    }

    UpdateMeteorShowersOutputBoundary getMeteorShowers() {
        return meteorShowers;
    }
}
