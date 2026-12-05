package use_case.generate_mob_waves;

import entity.Enemy;
import java.util.Objects;

/**
 * Wraps a mob's behaviour so that its body is solid: after the mob takes its turn, a player who
 * has just come into contact with it is pushed straight away, without being hurt. This stops a
 * player from hugging a big mob, like a boss, to stay inside its blind spots. A mob in mid-air
 * (see {@link Enemy#isAirborne()}) or defeated pushes nothing and counts as not touching.
 *
 * <p>Only a new contact is shoved, not every tick a contact lasts: a player pinned against the
 * edge of the world or a wall, whom the push cannot move apart from the mob, would otherwise be
 * shoved again every tick and never get to steer away.
 */
public final class ShovingBehavior implements EnemyBehavior<BossCombatContext> {
    private final EnemyBehavior<? super BossCombatContext> inner;

    /**
     * Creates the wrapper.
     *
     * @param inner the behaviour that moves and attacks
     * @throws NullPointerException if the behaviour is null
     */
    public ShovingBehavior(EnemyBehavior<? super BossCombatContext> inner) {
        this.inner = Objects.requireNonNull(inner);
    }

    @Override
    public void act(Enemy enemy, BossCombatContext context) {
        inner.act(enemy, context);
        boolean touching = !enemy.isDefeated() && !enemy.isAirborne()
                && enemy.getHitbox().touches(context.getPlayerHitbox());
        boolean contactIsNew = touching && !enemy.isTouchingPlayer();
        enemy.setTouchingPlayer(touching);
        if (contactIsNew) {
            context.shovePlayer(enemy.getHitbox());
        }
    }
}
