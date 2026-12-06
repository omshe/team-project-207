package use_case.generate_mob_waves;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Adds a boss to every few waves of another roster (Decorator pattern), leaving the rest of each
 * wave exactly as that roster made it.
 *
 * <p>On a boss wave (every {@code interval}th wave: with an interval of 5, waves 5, 10, 15, ...)
 * it asks the inner roster for the wave as usual, then replaces one mob with the boss: the
 * first mob of the replaceable kind (normally a slime), or the last mob if the wave rolled none.
 * The boss is stronger every time it comes back: it has {@code baseHealth} in the first boss
 * wave and {@code healthPerReturn} more in each later one. Every other wave is passed through
 * unchanged.
 */
public final class BossWaveRoster implements WaveRoster {
    private final WaveRoster inner;
    private final EnemyKind boss;
    private final EnemyKind replaceable;
    private final int interval;
    private final int healthPerReturn;

    /**
     * Creates the roster.
     *
     * @param inner           the roster that makes every wave before the boss is added
     * @param boss            the boss kind; its health is used in the first boss wave
     * @param replaceable     the kind the boss replaces when the wave has one, such as the slime
     * @param interval        how many waves apart boss waves are; at least 1
     * @param healthPerReturn how much more health the boss has in each later boss wave; not
     *                        negative
     * @throws NullPointerException     if a roster or kind is null
     * @throws IllegalArgumentException if a number is out of range, or the boss shares a type ID
     *     with one of the inner roster's kinds
     */
    public BossWaveRoster(WaveRoster inner, EnemyKind boss, EnemyKind replaceable, int interval,
                          int healthPerReturn) {
        this.inner = Objects.requireNonNull(inner);
        this.boss = Objects.requireNonNull(boss);
        this.replaceable = Objects.requireNonNull(replaceable);
        if (interval < 1 || healthPerReturn < 0) {
            throw new IllegalArgumentException("Boss waves need an interval of at least 1 and "
                    + "a health gain that is not negative");
        }
        for (EnemyKind kind : inner.getKinds()) {
            if (kind.getTypeId().equals(boss.getTypeId())) {
                throw new IllegalArgumentException("The boss shares the type ID "
                        + boss.getTypeId() + " with another kind");
            }
        }
        this.interval = interval;
        this.healthPerReturn = healthPerReturn;
    }

    @Override
    public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
        List<EnemyKind> kinds = new ArrayList<>(inner.chooseKinds(waveNumber, enemyCount));
        if (!isBossWave(waveNumber)) {
            return kinds;
        }
        kinds.set(replacedIndex(kinds), bossFor(waveNumber));
        return kinds;
    }

    @Override
    public List<EnemyKind> getKinds() {
        List<EnemyKind> kinds = new ArrayList<>(inner.getKinds());
        kinds.add(boss);
        return kinds;
    }

    /**
     * Returns whether the given wave brings the boss.
     *
     * @param waveNumber which wave, starting at 1
     * @return {@code true} for every {@code interval}th wave
     */
    public boolean isBossWave(int waveNumber) {
        return waveNumber > 0 && waveNumber % interval == 0;
    }

    /** The first mob of the replaceable kind, or the last mob if there is none. */
    private int replacedIndex(List<EnemyKind> kinds) {
        for (int index = 0; index < kinds.size(); index++) {
            if (kinds.get(index).getTypeId().equals(replaceable.getTypeId())) {
                return index;
            }
        }
        return kinds.size() - 1;
    }

    /** The boss with the health it has in this wave: more every time it returns. */
    private EnemyKind bossFor(int waveNumber) {
        int earlierBossWaves = waveNumber / interval - 1;
        long health = boss.getMaxHealth() + (long) earlierBossWaves * healthPerReturn;
        return boss.withMaxHealth((int) Math.min(health, Integer.MAX_VALUE));
    }
}
