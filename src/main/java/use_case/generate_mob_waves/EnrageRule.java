package use_case.generate_mob_waves;

import entity.Enemy;
import java.util.Objects;

/**
 * Immutable rule for a boss's second phase: once its health falls to a share of its maximum, it
 * roars, becomes faster for good and attacks at a quicker pace.
 */
public final class EnrageRule {
    private final double healthShare;
    private final double speedMultiplier;
    private final BossPace enragedPace;
    private final TimedMove roar;

    /**
     * Creates the rule.
     *
     * @param healthShare     the boss enrages once its health is at most this share of its
     *                        maximum (0.5 means half); above 0 and at most 1
     * @param speedMultiplier how many times faster it moves once enraged; finite, at least 1
     * @param enragedPace     its attack timing once enraged
     * @param roar            the move it plays as it becomes enraged
     * @throws NullPointerException     if the pace or roar is null
     * @throws IllegalArgumentException if the share or multiplier is out of range
     */
    public EnrageRule(double healthShare, double speedMultiplier, BossPace enragedPace,
                      TimedMove roar) {
        if (!(healthShare > 0 && healthShare <= 1) || !Double.isFinite(speedMultiplier)
                || speedMultiplier < 1) {
            throw new IllegalArgumentException("Invalid enrage rule: health share "
                    + healthShare + ", speed x" + speedMultiplier);
        }
        this.healthShare = healthShare;
        this.speedMultiplier = speedMultiplier;
        this.enragedPace = Objects.requireNonNull(enragedPace);
        this.roar = Objects.requireNonNull(roar);
    }

    /**
     * Returns whether the boss should become enraged now.
     *
     * @param boss the boss; never defeated
     * @return {@code true} if it is not enraged yet and its health is at most the share
     */
    public boolean isDue(Enemy boss) {
        return !boss.isEnraged() && boss.getHealth() <= boss.getMaxHealth() * healthShare;
    }

    /**
     * Returns the speed multiplier applied once.
     *
     * @return at least 1
     */
    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    /**
     * Returns the boss's attack timing once enraged.
     *
     * @return the enraged pace
     */
    public BossPace getEnragedPace() {
        return enragedPace;
    }

    /**
     * Returns the move played on becoming enraged.
     *
     * @return the roar
     */
    public TimedMove getRoar() {
        return roar;
    }
}
