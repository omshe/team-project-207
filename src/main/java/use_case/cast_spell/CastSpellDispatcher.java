package use_case.cast_spell;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Routes one casting request to its registered handler without assuming an effect type. */
public final class CastSpellDispatcher implements CastSpellInputBoundary {
    private final Map<String, CastSpellInputBoundary> handlers;
    private final CastSpellOutputBoundary presenter;

    /**
     * Freezes the registry; multiple IDs may deliberately share a projectile handler.
     *
     * @param handlers accepted spell IDs and their handlers
     * @param presenter receives lookup failure only; selected handlers own their outcome
     * @throws NullPointerException if a collaborator or registry entry is null
     */
    public CastSpellDispatcher(Map<String, CastSpellInputBoundary> handlers,
                               CastSpellOutputBoundary presenter) {
        this.handlers = Map.copyOf(handlers);
        this.presenter = Objects.requireNonNull(presenter);
    }

    /** {@inheritDoc} */
    @Override
    public void execute(CastSpellInputData inputData) {
        Objects.requireNonNull(inputData);
        String id = inputData.getSpellId();
        if (id == null || !handlers.containsKey(id)) {
            presenter.prepareFailView("That spell is unavailable.");
            return;
        }
        handlers.get(id).execute(inputData);
    }

    /**
     * Supplies recognition with exactly the registered castable IDs.
     *
     * @return an immutable set, including projectile and immediate spell IDs
     */
    public Set<String> getAvailableSpellIds() {
        return handlers.keySet();
    }
}
