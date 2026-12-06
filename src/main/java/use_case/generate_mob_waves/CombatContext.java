package use_case.generate_mob_waves;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import entity.MovementSpace;

/**
 * What one enemy may see and do during its turn of a tick. The Generate Mob Waves interactor
 * builds one per enemy per tick and passes it to that enemy's {@link EnemyBehavior}, so
 * behaviours never touch storage, other enemies or the player object directly. A boss gets
 * more: see {@link BossCombatContext}.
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
     * Launches a missile at the player. It starts moving on the next tick and hurts the player
     * if it reaches it.
     *
     * @param projectile the missile, with its damage
     */
    void fireProjectile(EnemyProjectile projectile);
}
