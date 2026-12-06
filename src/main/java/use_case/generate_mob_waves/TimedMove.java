package use_case.generate_mob_waves;

import entity.Enemy;

/**
 * One named, timed action of a mob with several attacks, such as a boss's swipe or slam
 * (Strategy pattern). The mob's behaviour decides <em>when</em> to start a move; the move decides
 * what happens on each tick while it plays.
 */
public interface TimedMove {
    /**
     * Returns the move's name, which the enemy carries while the move plays (see
     * {@link Enemy#getAttackId()}) so the view can show the matching animation.
     *
     * @return a stable, non-blank name, such as {@code "slam"}
     */
    String getName();

    /**
     * Starts the move: the enemy begins a swing with this move's name and timing.
     *
     * <p>Contract: the caller has checked that the enemy is alive and not already attacking.
     * Afterwards {@link Enemy#isAttacking()} is {@code true} and {@link Enemy#getAttackId()}
     * returns {@link #getName()}.
     *
     * @param enemy the enemy starting the move
     * @param context what the enemy may see and do this tick
     */
    void start(Enemy enemy, BossCombatContext context);

    /**
     * Plays one more tick of the move. It counts the swing with {@link Enemy#advanceAttack()}
     * and may move the enemy or hit the player, as this move does.
     *
     * <p>Contract: called once per tick while the enemy is attacking with this move. The move
     * ends by itself once the swing's duration has been counted.
     *
     * @param enemy the enemy playing the move
     * @param context what the enemy may see and do this tick
     */
    void continueMove(Enemy enemy, BossCombatContext context);
}
