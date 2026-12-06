package use_case.raise_shield;

/** One tick's shield input: whether the player is holding the shield up. Immutable. */
public final class RaiseShieldInputData {
    private final boolean held;

    /**
     * Creates the input for one tick.
     *
     * @param held whether the shield key is held this tick
     */
    public RaiseShieldInputData(boolean held) {
        this.held = held;
    }

    /**
     * Returns whether the shield key is held.
     *
     * @return {@code true} while the player holds the shield up
     */
    public boolean isHeld() {
        return held;
    }
}
