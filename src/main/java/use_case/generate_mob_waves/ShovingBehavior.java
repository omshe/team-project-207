package use_case.generate_mob_waves;

import entity.Enemy;
import java.util.Objects;

/**
 * Wraps a mob's behaviour so that its body is solid: after the mob takes its turn, a player
 * touching it is pushed straight away, without being hurt. This stops a player from hugging a
 * big mob, like a boss, to stay inside its blind spots. A mob in mid-air (see
 * {@link Enemy#isAirborne()}) or defeated pushes nothing.
 */
public final class ShovingBehavior implements EnemyBehavior {
    private final EnemyBehavior inner;

    /**
     * Creates the wrapper.
     *
     * @param inner the behaviour that moves and attacks
     * @throws NullPointerException if the behaviour is null
     */
    public ShovingBehavior(EnemyBehavior inner) {
        this.inner = Objects.requireNonNull(inner);
    }

    @Override
    public void act(Enemy enemy, CombatContext context) {
        inner.act(enemy, context);
        if (enemy.isDefeated() || enemy.isAirborne()) {
            return;
        }
        if (enemy.getHitbox().touches(context.getPlayerHitbox())) {
            context.shovePlayer(enemy.getHitbox());
        }
    }
}
