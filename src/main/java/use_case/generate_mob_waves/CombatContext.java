package use_case.generate_mob_waves;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import entity.MovementSpace;

/**
 * What one enemy may see and do during its turn of a tick. The Generate Mob Waves interactor
 * builds one per enemy per tick and passes it to that enemy's {@link EnemyBehavior}, so
 * behaviours never touch storage, other enemies or the player object directly.
 */
public interface CombatContext {
    /**
     * Returns the player's hitbox at its position for this tick.
     *
     * @return the player's current hitbox
     */
    Hitbox getPlayerHitbox();

    /**
     * Returns the movement rules for this enemy this tick: inside the world, on walkable ground,
     * and not crowding another living enemy.
     *
     * @return the space every step of this enemy must be allowed by
     */
    MovementSpace getMovementSpace();

    /**
     * Returns the movement rules for this enemy this tick if it ignores the other enemies:
     * inside the world and on walkable ground only. For a boss barging through its own wave,
     * which would otherwise be stopped dead by the mobs crowding the player.
     *
     * @return the space that allows any step onto standable ground
     */
    MovementSpace getGroundSpace();

    /**
     * Moves the enemy one tick toward the player, finding a way around walls, water and other
     * mobs (see {@link ChaseStrategy#chase}). It stops once it touches the player.
     *
     * @param chaser the enemy whose turn it is; never another enemy
     */
    void chasePlayer(Enemy chaser);

    /**
     * Hurts the player and knocks it straight away from the source of the hit. Does nothing once
     * the player is defeated. If the player's raised shield faces the source, the shield takes
     * the hit and breaks: the player loses no health but is still knocked away.
     *
     * @param damage health to remove; must not be negative
     * @param source the hitbox the blow comes from (the attacker, or its arrow)
     */
    void hitPlayer(int damage, Hitbox source);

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

    /**
     * Launches a missile at the player. It starts moving on the next tick and hurts the player
     * if it reaches it.
     *
     * @param projectile the missile, with its damage
     */
    void fireProjectile(EnemyProjectile projectile);
}
