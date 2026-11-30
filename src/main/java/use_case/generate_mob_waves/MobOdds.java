package use_case.generate_mob_waves;

/**
 * Immutable odds of one kind of mob appearing in a random slot, rising every wave up to a cap.
 *
 * <p>For the {@code n}th wave after the scripted ones ({@code n = 0} for the first random wave)
 * the chance is {@code min(cap, start + perWave * n)}, so later waves get steadily harder until
 * the cap is reached.
 */
public final class MobOdds {
    private final double start;
    private final double perWave;
    private final double cap;

    /**
     * Creates the odds.
     *
     * @param start   chance in the first random wave; between 0 and {@code cap}
     * @param perWave how much the chance grows each later wave; finite and not negative
     * @param cap     the highest the chance ever gets; at most 1
     * @throws IllegalArgumentException if a value is out of range
     */
    public MobOdds(double start, double perWave, double cap) {
        if (!Double.isFinite(start) || !Double.isFinite(perWave) || !Double.isFinite(cap)
                || start < 0 || perWave < 0 || start > cap || cap > 1) {
            throw new IllegalArgumentException("Odds need 0 <= start <= cap <= 1 and a "
                    + "non-negative step, got " + start + ", " + perWave + ", " + cap);
        }
        this.start = start;
        this.perWave = perWave;
        this.cap = cap;
    }

    /**
     * Returns odds that never change.
     *
     * @param chance the chance in every random wave; between 0 and 1
     * @return odds with no growth
     * @throws IllegalArgumentException if the chance is out of range
     */
    public static MobOdds fixed(double chance) {
        return new MobOdds(chance, 0, chance);
    }

    /**
     * Returns the chance for a random wave.
     *
     * @param wavesAfterScript how many random waves came before this one (0 for the first)
     * @return {@code min(cap, start + perWave * wavesAfterScript)}
     */
    public double chanceAt(int wavesAfterScript) {
        return Math.min(cap, start + perWave * Math.max(0, wavesAfterScript));
    }

    /**
     * Returns the highest the chance ever gets.
     *
     * @return the cap, between 0 and 1
     */
    public double getCap() {
        return cap;
    }
}
