package interface_adapter.cast_spell;

import interface_adapter.camera.CameraViewport;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import use_case.cast_spell.CastSpellInputBoundary;
import use_case.cast_spell.CastSpellInputData;
import use_case.cast_spell.UpdateMeteorShowersInputBoundary;
import use_case.cast_spell.UpdateProjectilesInputBoundary;

/**
 * Queues casting input and forwards it to the use cases on the game-loop thread.
 * Spell validation and projectile rules belong to the interactors.
 */
public final class CastSpellController {
    private final CastSpellInputBoundary castSpell;
    private final UpdateProjectilesInputBoundary updateProjectiles;
    private final Optional<UpdateMeteorShowersInputBoundary> updateMeteors;
    private final Queue<CastSpellInputData> pendingRequests =
            new ConcurrentLinkedQueue<>();
    private boolean acceptingInput = true;

    /**
     * Creates a controller for launching and updating projectiles.
     *
     * @param castSpell the launch use case
     * @param updateProjectiles the projectile simulation use case
     * @throws NullPointerException if either boundary is null
     */
    public CastSpellController(CastSpellInputBoundary castSpell,
                               UpdateProjectilesInputBoundary updateProjectiles) {
        this(castSpell, updateProjectiles, Optional.empty());
    }

    /**
     * Creates the shared queue with an additional scheduled-meteor update.
     *
     * @param castSpell existing registered casting dispatcher
     * @param updateProjectiles unchanged projectile update boundary
     * @param updateMeteors scheduled meteor update boundary
     * @throws NullPointerException if a collaborator is null
     */
    public CastSpellController(CastSpellInputBoundary castSpell,
                               UpdateProjectilesInputBoundary updateProjectiles,
                               UpdateMeteorShowersInputBoundary updateMeteors) {
        this(castSpell, updateProjectiles, Optional.of(updateMeteors));
    }

    private CastSpellController(CastSpellInputBoundary castSpell,
                                UpdateProjectilesInputBoundary updateProjectiles,
                                Optional<UpdateMeteorShowersInputBoundary> updateMeteors) {
        this.castSpell = Objects.requireNonNull(castSpell);
        this.updateProjectiles = Objects.requireNonNull(updateProjectiles);
        this.updateMeteors = updateMeteors;
    }

    /**
     * Queues one immutable request without running either use case.
     * May be called from Swing's event thread or a recognition worker.
     * Values are forwarded unchanged for validation by the launch use case.
     *
     * @param spellId the requested spell identifier
     * @param targetWorldX the horizontal world reference used to establish direction
     * @param targetWorldY the vertical world reference used to establish direction
     */
    public synchronized void queueCast(String spellId, double targetWorldX, double targetWorldY) {
        if (acceptingInput) {
            pendingRequests.add(new CastSpellInputData(spellId, targetWorldX, targetWorldY));
        }
    }

    /**
     * Permanently detaches casting input from a session that is exiting or being discarded.
     * Call after pausing its loop; late recognition deliveries are then ignored.
     */
    public synchronized void closeInput() {
        acceptingInput = false;
        pendingRequests.clear();
    }

    /**
     * Captures a pointer target in world coordinates using the frame visible at the press.
     *
     * @param spellId requested spell
     * @param viewport displayed frame, or null to ignore input before a frame is available
     * @param screenX pointer x in logical screen pixels
     * @param screenY pointer y in logical screen pixels
     */
    public void queueScreenCast(String spellId, CameraViewport viewport,
                                double screenX, double screenY) {
        if (viewport != null) {
            queueCast(spellId, viewport.toWorldX(screenX), viewport.toWorldY(screenY));
        }
    }

    /**
     * Forwards requests in queue order, then updates projectiles and optional meteors once.
     * Call once per tick on the game-loop thread, after player and enemy movement.
     * Newly launched projectiles participate in this tick's projectile update.
     * A request arriving during this method may be processed this tick or the next.
     * Only the game-loop thread may call this method.
     */
    public void tick() {
        CastSpellInputData request = pendingRequests.poll();
        while (request != null) {
            castSpell.execute(request);
            request = pendingRequests.poll();
        }
        updateProjectiles.execute();
        updateMeteors.ifPresent(updater -> updater.execute());
    }
}
