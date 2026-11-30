package use_case.generate_mob_waves;

import entity.Hitbox;
import java.util.ArrayList;
import java.util.List;

/**
 * Combines spawn strategies in order of preference: the candidates of the first strategy come
 * first, then those of the next, and so on (Composite pattern).
 *
 * <p>Because the interactor takes the first valid candidate for each mob, later strategies are
 * only used when the earlier ones offer no valid spot, for example a near-player strategy whose
 * spots all fall outside a small world, backed by spots along the world's edges.
 */
public final class FirstAvailableSpawnPositionStrategy implements SpawnPositionStrategy {
    private final List<SpawnPositionStrategy> strategies;

    /**
     * Creates the combination.
     *
     * @param strategies the strategies, most preferred first; at least one
     * @throws IllegalArgumentException if no strategy is given
     * @throws NullPointerException     if a strategy is null
     */
    public FirstAvailableSpawnPositionStrategy(SpawnPositionStrategy... strategies) {
        if (strategies.length == 0) {
            throw new IllegalArgumentException("Need at least one spawn strategy");
        }
        this.strategies = List.of(strategies);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns every strategy's candidates, in the order the strategies were given.
     */
    @Override
    public List<Hitbox> proposeCandidates(double enemyWidth, double enemyHeight,
                                          double worldWidth, double worldHeight,
                                          Hitbox playerHitbox) {
        List<Hitbox> candidates = new ArrayList<>();
        for (SpawnPositionStrategy strategy : strategies) {
            candidates.addAll(strategy.proposeCandidates(enemyWidth, enemyHeight, worldWidth,
                    worldHeight, playerHitbox));
        }
        return candidates;
    }
}
