package use_case.generate_mob_waves;

import entity.Hitbox;
import entity.MovementSpace;

/**
 * What a boss may see and do during its turn of a tick: everything an ordinary mob may (see
 * {@link CombatContext}), plus what only a boss's moves need: barging through its own wave,
 * shoving the player aside, and checking a shockwave's path along the ground. These are kept
 * apart so that ordinary mobs, and the test doubles that stand in for their context, depend
 * only on what they use.
 */
public interface BossCombatContext extends CombatContext {
    /**
     * Returns the movement rules for this enemy this tick if it ignores the other enemies:
     * inside the world and on walkable ground only. For a boss barging through its own wave,
     * which would otherwise be stopped dead by the mobs crowding the player.
     *
     * @return the space that allows any step onto standable ground
     */
    MovementSpace getGroundSpace();

    /**
     * Pushes the player straight away from the source without hurting it, as when it walks
     * into a heavy mob. Does nothing once the player is defeated, or while a blow that hurt it
     * is still pushing it, so the shove never cuts that knockback, and its hurt flash, short.
     *
     * @param source the hitbox doing the pushing
     */
    void shovePlayer(Hitbox source);

    /**
     * Returns whether something shaped like {@code from} could slide along the ground in a
     * straight line until it touches {@code to}, staying inside the world and off walls and
     * water the whole way. Other mobs and the player do not block it.
     *
     * @param from where the sliding thing starts
     * @param to   what it slides toward
     * @return {@code true} if the straight path is clear ground
     */
    boolean hasGroundPath(Hitbox from, Hitbox to);
}
