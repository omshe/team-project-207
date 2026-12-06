package use_case.cast_spell;

import entity.Enemy;
import entity.Player;
import java.util.List;

/** Supplies only the session objects needed by an immediate enemy-targeting spell. */
public interface EnemyTargetingDataAccessInterface {
    /**
     * Returns the same player used by movement and combat.
     *
     * @return the current session's live player entity
     */
    Player getPlayer();

    /**
     * Returns a stable ordered snapshot of living enemy references.
     * The caller may apply entity operations on the game-loop thread. It must not expose
     * these live references to presentation. Defeated entries are defensively ignored.
     *
     * @return an unmodifiable snapshot in stable session order
     */
    List<Enemy> getEnemies();
}
