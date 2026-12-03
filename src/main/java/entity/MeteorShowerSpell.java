package entity;

/** Defines Meteor Shower using the star glyph's unchanged recognition identity. */
public final class MeteorShowerSpell implements Spell {
    /** {@inheritDoc} */
    @Override
    public String getId() {
        return "starburst";
    }

    /** {@inheritDoc} */
    @Override
    public String getName() {
        return "Meteor Shower";
    }
}
