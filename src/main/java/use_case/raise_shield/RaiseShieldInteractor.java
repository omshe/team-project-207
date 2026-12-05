package use_case.raise_shield;

import entity.Player;
import entity.Shield;
import java.util.Objects;

/**
 * Raises, holds and lowers the player's shield each tick (Use Case 11).
 *
 * <p>Every tick it updates the shield with whether the player holds it up, then presents the
 * result. A defeated player's shield stays down (extension 1b). Absorbing attacks is not done
 * here: the mob waves ask the shared shield to absorb one when it reaches the player.
 */
public final class RaiseShieldInteractor implements RaiseShieldInputBoundary {
    private final RaiseShieldDataAccessInterface dataAccess;
    private final RaiseShieldOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param dataAccess the session's player and shield
     * @param presenter  receives the shield's state once per tick
     * @throws NullPointerException if either argument is null
     */
    public RaiseShieldInteractor(RaiseShieldDataAccessInterface dataAccess,
                                 RaiseShieldOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    /** {@inheritDoc} */
    @Override
    public void execute(RaiseShieldInputData inputData) {
        Objects.requireNonNull(inputData);
        Player player = dataAccess.getPlayer();
        Shield shield = dataAccess.getShield();

        // A defeated player cannot hold the shield up.
        boolean held = inputData.isHeld() && player.isAlive();
        shield.update(held);

        presenter.present(new RaiseShieldOutputData(shield.isRaised(),
                shield.getBrokenTicksLeft(), shield.getBreakTicks(), shield.hasAbsorbed(),
                shield.getTicksSinceAbsorb()));
    }
}
