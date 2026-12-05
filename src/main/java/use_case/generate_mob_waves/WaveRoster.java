package use_case.generate_mob_waves;

import java.util.List;

/**
 * Decides which kinds of mob make up each wave (Strategy pattern). The interactor decides how
 * many mobs a wave has and where they stand; the roster only decides what they are.
 */
public interface WaveRoster {
    /**
     * Chooses the kind of every mob in a wave.
     *
     * @param waveNumber which wave, starting at 1
     * @param enemyCount how many mobs the wave has; at least 1
     * @return exactly {@code enemyCount} kinds, in spawn order. Each one has the type ID and
     *     behaviour of a kind in {@link #getKinds()}; it may be a copy that differs only in
     *     starting health (see {@link EnemyKind#withMaxHealth(int)}), like a returning boss, so
     *     callers match chosen kinds to listed ones by type ID, not by identity
     */
    List<EnemyKind> chooseKinds(int waveNumber, int enemyCount);

    /**
     * Returns every kind this roster can choose, one per type ID, so the interactor can find
     * each living mob's behaviour by its type ID.
     *
     * @return the kinds, each with a different type ID; never empty
     */
    List<EnemyKind> getKinds();
}
