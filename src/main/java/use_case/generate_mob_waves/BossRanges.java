package use_case.generate_mob_waves;

import entity.Hitbox;

/**
 * Immutable distances that decide which of a boss's moves suit where the player is. Each is a
 * gap between the boss's and the player's hitboxes (see {@link Hitbox#separationFrom}).
 */
public final class BossRanges {
    private final double comboRange;
    private final double leapMinGap;
    private final double leapMaxGap;

    /**
     * Creates the ranges.
     *
     * @param comboRange largest gap at which the lunging combo starts, in pixels; finite and
     *                   not negative
     * @param leapMinGap smallest gap at which the boss leaps, in pixels; finite and not
     *                   negative
     * @param leapMaxGap largest gap at which the boss leaps, in pixels; finite and at least
     *                   {@code leapMinGap}
     * @throws IllegalArgumentException if a value is out of range
     */
    public BossRanges(double comboRange, double leapMinGap, double leapMaxGap) {
        if (!Double.isFinite(comboRange) || comboRange < 0 || !Double.isFinite(leapMinGap)
                || leapMinGap < 0 || !Double.isFinite(leapMaxGap) || leapMaxGap < leapMinGap) {
            throw new IllegalArgumentException("Invalid boss ranges: " + comboRange + ", "
                    + leapMinGap + " to " + leapMaxGap);
        }
        this.comboRange = comboRange;
        this.leapMinGap = leapMinGap;
        this.leapMaxGap = leapMaxGap;
    }

    /**
     * Returns whether the combo suits the gap.
     *
     * @param gap the gap between the hitboxes, in pixels
     * @return {@code true} if it is at most the combo range
     */
    public boolean suitsCombo(double gap) {
        return gap <= comboRange + Hitbox.CONTACT_TOLERANCE;
    }

    /**
     * Returns whether a leap suits the gap.
     *
     * @param gap the gap between the hitboxes, in pixels
     * @return {@code true} if it is between the leap's smallest and largest gaps
     */
    public boolean suitsLeap(double gap) {
        return gap >= leapMinGap && gap <= leapMaxGap;
    }
}
