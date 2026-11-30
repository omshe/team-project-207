package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import entity.MovementSpace;

/**
 * How a mob finds its way to the player (Strategy pattern). Mob behaviours decide <em>when</em>
 * to chase; this decides <em>which way</em>, so a smarter route-finder can be plugged in
 * without changing any behaviour.
 */
public interface ChaseStrategy {
    /**
     * Moves the chaser one tick toward the target.
     *
     * <p>Contract: the chaser moves at most its speed, every step is allowed by {@code space},
     * and it never ends overlapping the target. It stops once it touches the target, like
     * {@link Enemy#pursue(Hitbox, MovementSpace)}. When it cannot get any closer this tick it
     * may stay put.
     *
     * @param chaser  the living mob that moves
     * @param target  the hitbox to reach, normally the player's, at its position for this tick
     * @param space   decides which steps are allowed (map, world edges and other mobs)
     * @param terrain where mobs could stand on the map alone; must answer the same for the
     *                same area every time, because answers may be remembered
     */
    void chase(Enemy chaser, Hitbox target, MovementSpace space, StandableArea terrain);
}
