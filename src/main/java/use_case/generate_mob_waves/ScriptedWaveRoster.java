package use_case.generate_mob_waves;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * The game's wave line-up: three scripted waves that introduce each kind of mob, then random
 * mixes.
 *
 * <ul>
 *   <li><b>Wave 1:</b> only slimes.</li>
 *   <li><b>Wave 2:</b> slimes, except one archer.</li>
 *   <li><b>Wave 3:</b> one orc, one archer, and slimes for the rest.</li>
 *   <li><b>Wave 4 on:</b> each mob makes one roll, independently: an archer with the archer
 *       chance, an orc with the orc chance, and otherwise a slime. Both chances can rise every
 *       wave up to their caps ({@link MobOdds}), so later waves hold more archers and orcs.</li>
 * </ul>
 * If a scripted wave is too small to hold its special mobs, the archer is placed before the orc.
 * Slimes come first in spawn order, so the special mobs are placed last.
 *
 * <p>The random number generator is passed in, so a test can use a seeded one and get the same
 * waves every run.
 */
public final class ScriptedWaveRoster implements WaveRoster {
    /** The first wave made by random rolls instead of the script. */
    private static final int FIRST_RANDOM_WAVE = 4;

    private final EnemyKind slime;
    private final EnemyKind archer;
    private final EnemyKind orc;
    private final Random random;
    private final MobOdds archerOdds;
    private final MobOdds orcOdds;

    /**
     * Creates a roster whose chances from wave 4 on never change.
     *
     * @param slime        the basic mob
     * @param archer       the ranged mob
     * @param orc          the brute
     * @param random       where the randomness for wave 4 on comes from
     * @param archerChance chance from wave 4 on that a mob is an archer; between 0 and 1
     * @param orcChance    chance from wave 4 on that a mob is an orc; between 0 and 1, and at most
     *                     {@code 1 - archerChance}
     * @throws NullPointerException     if a kind or the random source is null
     * @throws IllegalArgumentException if the chances are out of range, or two kinds share a type
     */
    public ScriptedWaveRoster(EnemyKind slime, EnemyKind archer, EnemyKind orc, Random random,
                              double archerChance, double orcChance) {
        this(slime, archer, orc, random, MobOdds.fixed(archerChance), MobOdds.fixed(orcChance));
    }

    /**
     * Creates a roster whose archer and orc chances rise every wave from wave 4 on.
     *
     * @param slime      the basic mob
     * @param archer     the ranged mob
     * @param orc        the brute
     * @param random     where the randomness for wave 4 on comes from
     * @param archerOdds how likely a mob is to be an archer, wave by wave
     * @param orcOdds    how likely a mob is to be an orc, wave by wave; the two caps together must
     *                   be at most 1, so the chances never add up to more than 1
     * @throws NullPointerException     if a kind, the random source or the odds are null
     * @throws IllegalArgumentException if the caps add up to more than 1, or two kinds share a
     *     type
     */
    public ScriptedWaveRoster(EnemyKind slime, EnemyKind archer, EnemyKind orc, Random random,
                              MobOdds archerOdds, MobOdds orcOdds) {
        this.slime = Objects.requireNonNull(slime);
        this.archer = Objects.requireNonNull(archer);
        this.orc = Objects.requireNonNull(orc);
        this.random = Objects.requireNonNull(random);
        this.archerOdds = Objects.requireNonNull(archerOdds);
        this.orcOdds = Objects.requireNonNull(orcOdds);
        if (archerOdds.getCap() + orcOdds.getCap() > 1) {
            throw new IllegalArgumentException("The archer and orc caps must add up to at most 1");
        }
        if (slime.getTypeId().equals(archer.getTypeId())
                || slime.getTypeId().equals(orc.getTypeId())
                || archer.getTypeId().equals(orc.getTypeId())) {
            throw new IllegalArgumentException("The three kinds need different type IDs");
        }
    }

    @Override
    public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
        if (waveNumber <= 1) {
            return scripted(enemyCount, 0, 0);
        }
        if (waveNumber == 2) {
            return scripted(enemyCount, 1, 0);
        }
        if (waveNumber == 3) {
            return scripted(enemyCount, 1, 1);
        }
        List<EnemyKind> kinds = new ArrayList<>();
        int wavesAfterScript = waveNumber - FIRST_RANDOM_WAVE;
        double archerChance = archerOdds.chanceAt(wavesAfterScript);
        double orcChance = orcOdds.chanceAt(wavesAfterScript);
        for (int index = 0; index < enemyCount; index++) {
            kinds.add(randomKind(archerChance, orcChance));
        }
        return kinds;
    }

    @Override
    public List<EnemyKind> getKinds() {
        return List.of(slime, archer, orc);
    }

    /** Slimes, then up to the given number of archers, then up to the given number of orcs. */
    private List<EnemyKind> scripted(int enemyCount, int archers, int orcs) {
        int archerCount = Math.min(archers, enemyCount);
        int orcCount = Math.min(orcs, enemyCount - archerCount);
        int slimeCount = enemyCount - archerCount - orcCount;
        List<EnemyKind> kinds = new ArrayList<>();
        addCopies(kinds, slime, slimeCount);
        addCopies(kinds, archer, archerCount);
        addCopies(kinds, orc, orcCount);
        return kinds;
    }

    private static void addCopies(List<EnemyKind> kinds, EnemyKind kind, int count) {
        for (int index = 0; index < count; index++) {
            kinds.add(kind);
        }
    }

    /** One draw: archer below the archer chance, orc in the next band, slime otherwise. */
    private EnemyKind randomKind(double archerChance, double orcChance) {
        double roll = random.nextDouble();
        if (roll < archerChance) {
            return archer;
        }
        if (roll < archerChance + orcChance) {
            return orc;
        }
        return slime;
    }
}
