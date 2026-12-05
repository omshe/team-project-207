package interface_adapter.shield;

import java.util.Objects;
import use_case.raise_shield.RaiseShieldInputBoundary;
import use_case.raise_shield.RaiseShieldInputData;

/**
 * Turns this tick's shield key into a Raise a Shield request. It holds no game rules: whether
 * the shield can go up is the use case's decision.
 */
public class ShieldController {
    private final RaiseShieldInputBoundary raiseShield;

    /**
     * Creates the controller.
     *
     * @param raiseShield the use case to run each tick
     * @throws NullPointerException if {@code raiseShield} is null
     */
    public ShieldController(RaiseShieldInputBoundary raiseShield) {
        this.raiseShield = Objects.requireNonNull(raiseShield);
    }

    /**
     * Updates the shield for one tick. Call once per tick on the game-loop thread, after the
     * player moves and before the mobs act, so a shield raised this tick already blocks.
     *
     * @param held whether the shield key is held this tick
     */
    public void tick(boolean held) {
        raiseShield.execute(new RaiseShieldInputData(held));
    }
}
