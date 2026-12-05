package use_case.raise_shield;

/**
 * Answers whether the player's shield is up, for rules that the shield blocks, such as
 * casting (ISP: the cast guard needs this one question and nothing else).
 */
public interface ShieldStatusDataAccessInterface {
    /**
     * Returns whether the player's shield is up right now.
     *
     * @return {@code true} while the shield is held and not broken
     */
    boolean isShieldRaised();
}
