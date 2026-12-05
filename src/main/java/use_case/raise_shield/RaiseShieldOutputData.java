package use_case.raise_shield;

/** The shield's state after one tick, in game units. Immutable. */
public final class RaiseShieldOutputData {
    private final boolean raised;
    private final int brokenTicksLeft;
    private final int breakTicks;
    private final boolean hasAbsorbed;
    private final int ticksSinceAbsorb;

    /**
     * Creates the shield's state after one tick.
     *
     * @param raised           whether the shield is up
     * @param brokenTicksLeft  how many more ticks the shield stays broken; 0 when it is ready
     * @param breakTicks       how long a whole break lasts, in ticks
     * @param hasAbsorbed      whether the shield has ever absorbed an attack
     * @param ticksSinceAbsorb ticks since the last absorbed attack; 0 if none yet
     */
    public RaiseShieldOutputData(boolean raised, int brokenTicksLeft, int breakTicks,
                                 boolean hasAbsorbed, int ticksSinceAbsorb) {
        this.raised = raised;
        this.brokenTicksLeft = brokenTicksLeft;
        this.breakTicks = breakTicks;
        this.hasAbsorbed = hasAbsorbed;
        this.ticksSinceAbsorb = ticksSinceAbsorb;
    }

    /**
     * Returns whether the shield is up.
     *
     * @return {@code true} while held and not broken
     */
    public boolean isRaised() {
        return raised;
    }

    /**
     * Returns how many more ticks the shield stays broken.
     *
     * @return 0 when the shield is ready
     */
    public int getBrokenTicksLeft() {
        return brokenTicksLeft;
    }

    /**
     * Returns how long a whole break lasts.
     *
     * @return the positive break length in ticks
     */
    public int getBreakTicks() {
        return breakTicks;
    }

    /**
     * Returns whether the shield has ever absorbed an attack.
     *
     * @return {@code true} once an attack has been absorbed
     */
    public boolean hasAbsorbed() {
        return hasAbsorbed;
    }

    /**
     * Returns how many ticks have passed since the last absorbed attack.
     *
     * @return 0 right after absorbing, or if nothing has been absorbed yet
     */
    public int getTicksSinceAbsorb() {
        return ticksSinceAbsorb;
    }
}
