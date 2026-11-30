package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import entity.MovementSpace;

/**
 * Heads straight for the target and walks along whatever is in the way (see
 * {@link Enemy#pursue(Hitbox, MovementSpace)}). No route is planned, so a mob can get stuck
 * behind a wall; it suits open fields and tests.
 */
public final class DirectChase implements ChaseStrategy {
    @Override
    public void chase(Enemy chaser, Hitbox target, MovementSpace space, StandableArea terrain) {
        chaser.pursue(target, space);
    }
}
