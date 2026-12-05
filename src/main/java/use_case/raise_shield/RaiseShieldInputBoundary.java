package use_case.raise_shield;

/** Called once per tick by the controller to raise, hold or lower the player's shield. */
public interface RaiseShieldInputBoundary {
    /**
     * Updates the shield by exactly one tick using this tick's input. The result is sent to the
     * output boundary once, before this returns; nothing is returned to the caller.
     *
     * @param inputData whether the player is holding the shield key this tick; must not be null
     */
    void execute(RaiseShieldInputData inputData);
}
