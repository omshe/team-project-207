package use_case.generate_mob_waves;

/**
 * Immutable attack timing for one phase of a boss fight: how long the boss waits between its
 * close-range attacks (swipe and combo share this wait), between ground slams, between leaps,
 * and after every move before it may start another (the lockout).
 */
public final class BossPace {
    private final int attackCooldownTicks;
    private final int slamCooldownTicks;
    private final int leapCooldownTicks;
    private final int lockoutTicks;

    /**
     * Creates the pace.
     *
     * @param attackCooldownTicks ticks from the start of a swipe or combo until the next may
     *                            start; not negative
     * @param slamCooldownTicks   ticks from the start of a slam until the next one (and from
     *                            the boss appearing until its first); at least 1
     * @param leapCooldownTicks   ticks from the start of a leap until the next one; not
     *                            negative
     * @param lockoutTicks        ticks after any move ends before another may start; not
     *                            negative
     * @throws IllegalArgumentException if a value is out of range
     */
    public BossPace(int attackCooldownTicks, int slamCooldownTicks, int leapCooldownTicks,
                    int lockoutTicks) {
        if (attackCooldownTicks < 0 || slamCooldownTicks < 1 || leapCooldownTicks < 0
                || lockoutTicks < 0) {
            throw new IllegalArgumentException("Invalid boss pace: " + attackCooldownTicks
                    + ", " + slamCooldownTicks + ", " + leapCooldownTicks + ", "
                    + lockoutTicks);
        }
        this.attackCooldownTicks = attackCooldownTicks;
        this.slamCooldownTicks = slamCooldownTicks;
        this.leapCooldownTicks = leapCooldownTicks;
        this.lockoutTicks = lockoutTicks;
    }

    /**
     * Returns the wait between close-range attacks.
     *
     * @return ticks, not negative
     */
    public int getAttackCooldownTicks() {
        return attackCooldownTicks;
    }

    /**
     * Returns the wait between slams.
     *
     * @return ticks, at least 1
     */
    public int getSlamCooldownTicks() {
        return slamCooldownTicks;
    }

    /**
     * Returns the wait between leaps.
     *
     * @return ticks, not negative
     */
    public int getLeapCooldownTicks() {
        return leapCooldownTicks;
    }

    /**
     * Returns the pause after every move before the next may start.
     *
     * @return ticks, not negative
     */
    public int getLockoutTicks() {
        return lockoutTicks;
    }
}
