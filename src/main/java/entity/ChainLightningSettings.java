package entity;

/** Immutable, validated targeting limits and damage for a single lightning cast. */
public final class ChainLightningSettings {
    private final int maxTargets;
    private final double initialReach;
    private final double aimTolerance;
    private final double jumpRange;
    private final int damage;

    /**
     * Creates settings independent of input devices and visual playback.
     *
     * @param maxTargets positive maximum number of distinct enemies per cast
     * @param initialReach positive finite distance from caster to first enemy centre
     * @param aimTolerance positive finite distance from aim to first enemy centre
     * @param jumpRange positive finite distance between enemy centres
     * @param damage positive health loss applied once to each selected enemy
     * @throws IllegalArgumentException if any limit or damage is invalid
     */
    public ChainLightningSettings(int maxTargets, double initialReach, double aimTolerance,
                                  double jumpRange, int damage) {
        if (maxTargets <= 0 || damage <= 0 || !positive(initialReach)
                || !positive(aimTolerance) || !positive(jumpRange)) {
            throw new IllegalArgumentException("Lightning limits and damage must be positive");
        }
        this.maxTargets = maxTargets;
        this.initialReach = initialReach;
        this.aimTolerance = aimTolerance;
        this.jumpRange = jumpRange;
        this.damage = damage;
    }

    /**
     * Returns the maximum number of distinct targets, including the first.
     *
     * @return the positive target cap
     */
    public int getMaxTargets() {
        return maxTargets;
    }

    /**
     * Returns the caster-to-first-target range in world pixels.
     *
     * @return the positive finite initial reach
     */
    public double getInitialReach() {
        return initialReach;
    }

    /**
     * Returns the first target's tolerance around the captured aim.
     *
     * @return the positive finite aim tolerance
     */
    public double getAimTolerance() {
        return aimTolerance;
    }

    /**
     * Returns the maximum distance of one enemy-to-enemy jump.
     *
     * @return the positive finite jump range
     */
    public double getJumpRange() {
        return jumpRange;
    }

    /**
     * Returns the damage applied once per selected target.
     *
     * @return the positive health loss
     */
    public int getDamage() {
        return damage;
    }

    private static boolean positive(double value) {
        return Double.isFinite(value) && value > 0;
    }
}
