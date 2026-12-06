package entity;

/** Defines the stable identity of the Chain Lightning spell. */
public final class ChainLightningSpell implements Spell {
    /** {@inheritDoc} */
    @Override
    public String getId() {
        return "chain_lightning";
    }

    /** {@inheritDoc} */
    @Override
    public String getName() {
        return "Chain Lightning";
    }
}
