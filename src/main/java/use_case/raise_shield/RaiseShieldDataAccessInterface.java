package use_case.raise_shield;

import entity.Player;
import entity.Shield;

/**
 * The game-session state that the Raise a Shield use case needs, and nothing more (ISP).
 *
 * <p>Implementations must return the <b>same</b> shield that the mob waves check when an
 * attack reaches the player, and the same player that moves and takes damage.
 */
public interface RaiseShieldDataAccessInterface {
    /**
     * Returns the player whose shield this is. The interactor only checks that it is alive.
     *
     * @return the session's single player
     */
    Player getPlayer();

    /**
     * Returns the player's shield, which the interactor updates in place.
     *
     * @return the session's single shield
     */
    Shield getShield();
}
