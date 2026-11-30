package use_case.generate_mob_waves;

import entity.Hitbox;

/**
 * Answers whether a mob could stand somewhere, judging only the map: inside the world and on
 * walkable ground. Other mobs and the player are ignored, so the answer stays the same for the
 * whole game, which is what lets a {@link ChaseStrategy} plan routes ahead of time.
 */
@FunctionalInterface
public interface StandableArea {
    /**
     * Returns whether a mob with this hitbox could stand there.
     *
     * @param area the hitbox to check
     * @return {@code true} if it is inside the world and every tile it covers is walkable
     */
    boolean isStandable(Hitbox area);
}
