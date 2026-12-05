package use_case.generate_mob_waves;

import entity.Enemy;

/**
 * How one kind of mob moves and attacks (Strategy pattern). A new kind of mob is added as a new
 * behaviour class plus an {@link EnemyKind}, without editing the interactor.
 *
 * <p>A behaviour names the narrowest context it needs: an ordinary mob's takes a
 * {@link CombatContext}, and a boss's takes a {@link BossCombatContext}, which adds what only
 * bosses use. The interactor gives every mob the full context, so either kind fits any mob.
 *
 * @param <C> the context the behaviour needs
 */
public interface EnemyBehavior<C extends CombatContext> {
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
    void act(Enemy enemy, C context);
}
