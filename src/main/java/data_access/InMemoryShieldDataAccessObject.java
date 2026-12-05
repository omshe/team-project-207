package data_access;

import entity.Player;
import entity.Shield;
import java.util.Objects;
import use_case.raise_shield.RaiseShieldDataAccessInterface;
import use_case.raise_shield.ShieldStatusDataAccessInterface;

/**
 * Keeps the player's shield in memory for the length of one game.
 *
 * <p>The player and shield are passed in rather than created here, so this object shares the
 * exact instances that the movement and mob-wave use cases use. Nothing is saved to disk.
 */
public class InMemoryShieldDataAccessObject
        implements RaiseShieldDataAccessInterface, ShieldStatusDataAccessInterface {
    private final Player player;
    private final Shield shield;

    /**
     * Creates the session's shield state.
     *
     * @param player the game's single player
     * @param shield the player's shield, shared with the mob waves
     * @throws NullPointerException if either argument is null
     */
    public InMemoryShieldDataAccessObject(Player player, Shield shield) {
        this.player = Objects.requireNonNull(player);
        this.shield = Objects.requireNonNull(shield);
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public Shield getShield() {
        return shield;
    }

    @Override
    public boolean isShieldRaised() {
        return shield.isRaised();
    }
}
