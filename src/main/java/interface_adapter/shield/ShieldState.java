package interface_adapter.shield;

/**
 * What the view shows of the player's shield, ready to draw. Immutable.
 */
public final class ShieldState {
    private final boolean raised;
    private final double rechargeProgress;
    private final double flashStrength;

    /**
     * Creates a snapshot.
     *
     * @param raised           whether to draw the shield in front of the wizard
     * @param rechargeProgress how far the shield has recharged, from 0 (just broke) to 1 (ready)
     * @param flashStrength    how strong the absorb flash is, from 0 (none) to 1 (just absorbed)
     */
    public ShieldState(boolean raised, double rechargeProgress, double flashStrength) {
        this.raised = raised;
        this.rechargeProgress = rechargeProgress;
        this.flashStrength = flashStrength;
    }

    /**
     * Returns the state before the first tick: shield down, ready, no flash.
     *
     * @return a lowered, ready shield
     */
    public static ShieldState ready() {
        return new ShieldState(false, 1, 0);
    }

    /**
     * Returns whether to draw the shield in front of the wizard.
     *
     * @return {@code true} while the shield is up
     */
    public boolean isRaised() {
        return raised;
    }

    /**
     * Returns how far the shield has recharged.
     *
     * @return 1 when ready; otherwise from 0 up to, but not including, 1
     */
    public double getRechargeProgress() {
        return rechargeProgress;
    }

    /**
     * Returns how strong the absorb flash is.
     *
     * @return 0 when there is no flash; up to 1 right after an attack is absorbed
     */
    public double getFlashStrength() {
        return flashStrength;
    }
}
