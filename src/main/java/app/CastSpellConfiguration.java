package app;

import interface_adapter.cast_spell.CastSpellController;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import use_case.cast_spell.CastSpellDispatcher;
import use_case.cast_spell.CastSpellInputBoundary;
import use_case.cast_spell.CastSpellOutputBoundary;
import use_case.cast_spell.UpdateMeteorShowersInputBoundary;
import use_case.cast_spell.UpdateProjectilesInputBoundary;

/** Assembles one cast queue and derives recognition availability from the same registry. */
final class CastSpellConfiguration {
    private final CastSpellController controller;
    private final Set<String> availableSpellIds;

    CastSpellConfiguration(Map<String, CastSpellInputBoundary> handlers,
                           CastSpellOutputBoundary presenter,
                           UpdateProjectilesInputBoundary projectileUpdates) {
        this(handlers, presenter, projectileUpdates, Optional.empty());
    }

    CastSpellConfiguration(Map<String, CastSpellInputBoundary> handlers,
                           CastSpellOutputBoundary presenter,
                           UpdateProjectilesInputBoundary projectileUpdates,
                           UpdateMeteorShowersInputBoundary meteorUpdates) {
        this(handlers, presenter, projectileUpdates, Optional.of(meteorUpdates));
    }

    private CastSpellConfiguration(Map<String, CastSpellInputBoundary> handlers,
                                   CastSpellOutputBoundary presenter,
                                   UpdateProjectilesInputBoundary projectileUpdates,
                                   Optional<UpdateMeteorShowersInputBoundary> meteorUpdates) {
        CastSpellDispatcher dispatcher = new CastSpellDispatcher(handlers, presenter);
        availableSpellIds = dispatcher.getAvailableSpellIds();
        if (meteorUpdates.isPresent()) {
            controller = new CastSpellController(
                    dispatcher, projectileUpdates, meteorUpdates.get());
        } else {
            controller = new CastSpellController(dispatcher, projectileUpdates);
        }
    }

    CastSpellController getController() {
        return controller;
    }

    Set<String> getAvailableSpellIds() {
        return availableSpellIds;
    }
}
