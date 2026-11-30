package use_case.generate_mob_waves;

import entity.Enemy;

/**
 * How one kind of mob moves and attacks (Strategy pattern). A new kind of mob is added as a new
 * behaviour class plus an {@link EnemyKind}, without editing the interactor.
 */
public interface EnemyBehavior {
    /**
     * Plays one tick of a living enemy's turn: move under the context's movement rules and attack
     * through the context when the attack lands.
     *
     * <p>Contract: called once per tick for every living enemy, in wave order, while the player is
     * alive. It may move the enemy, change its attack timers and call
     * {@link CombatContext#hitPlayer(int, entity.Hitbox)}; it must not change any other enemy.
     *
     * @param enemy   the enemy whose turn it is; never defeated
     * @param context what this enemy may see and do this tick
     */
    void act(Enemy enemy, CombatContext context);
}
