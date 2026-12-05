package use_case.cast_spell;

import java.util.Objects;

/**
 * Refuses every cast while the player's shield is up (Use Case 4, extension 1e; Use Case 11,
 * extension 2a), and passes every other cast on unchanged.
 *
 * <p>It wraps an existing cast handler behind the same input boundary (Decorator), so the
 * spells' own casting rules do not change and need not know that shields exist. It lives with
 * Cast a Spell because it is part of that use case's rules; it learns whether the shield is up
 * only through {@link ShieldStatusDataAccessInterface}, which this package owns, so Cast a Spell
 * never depends on the Raise a Shield use case.
 */
public final class ShieldCastGuard implements CastSpellInputBoundary {
    /** The feedback shown when a cast is refused because the shield is up. */
    public static final String SHIELD_UP_MESSAGE = "Lower your shield to cast.";

    private final CastSpellInputBoundary castSpell;
    private final ShieldStatusDataAccessInterface shieldStatus;
    private final CastSpellOutputBoundary presenter;

    /**
     * Creates the guard around one cast handler.
     *
     * @param castSpell    the handler that casts when the shield is down
     * @param shieldStatus says whether the player's shield is up
     * @param presenter    receives the refusal when the shield is up
     * @throws NullPointerException if any argument is null
     */
    public ShieldCastGuard(CastSpellInputBoundary castSpell,
                           ShieldStatusDataAccessInterface shieldStatus,
                           CastSpellOutputBoundary presenter) {
        this.castSpell = Objects.requireNonNull(castSpell);
        this.shieldStatus = Objects.requireNonNull(shieldStatus);
        this.presenter = Objects.requireNonNull(presenter);
    }

    /**
     * {@inheritDoc}
     *
     * <p>While the shield is up, nothing is cast and the presenter's fail view receives
     * {@link #SHIELD_UP_MESSAGE}. Otherwise the request goes to the wrapped handler unchanged,
     * which then owns the outcome.
     */
    @Override
    public void execute(CastSpellInputData inputData) {
        Objects.requireNonNull(inputData);
        if (shieldStatus.isShieldRaised()) {
            presenter.prepareFailView(SHIELD_UP_MESSAGE);
            return;
        }
        castSpell.execute(inputData);
    }
}
