package use_case.cast_spell;

import java.util.List;

/** Immutable meteor publication, separate from projectile and instant-path outputs. */
public final class UpdateMeteorShowersOutputData {
    private final long tick;
    private final List<MeteorShowerOutputData> showers;
    private final List<MeteorImpactOutputData> impacts;

    /**
     * Copies this update's state and new impacts without consuming another effect family.
     *
     * @param tick nonnegative meteor simulation tick
     * @param showers current shower snapshots
     * @param impacts newly resolved impacts only
     * @throws NullPointerException if a list or an element is null
     * @throws IllegalArgumentException if tick is negative
     */
    public UpdateMeteorShowersOutputData(long tick, List<MeteorShowerOutputData> showers,
                                        List<MeteorImpactOutputData> impacts) {
        if (tick < 0) {
            throw new IllegalArgumentException("Meteor tick must not be negative");
        }
        this.tick = tick;
        this.showers = List.copyOf(showers);
        this.impacts = List.copyOf(impacts);
    }

    /**
     * Returns the nonnegative meteor simulation tick.
     *
     * @return the nonnegative meteor simulation tick
     */
    public long getTick() {
        return tick;
    }

    /**
     * Returns the immutable active-shower snapshots.
     *
     * @return the immutable active-shower snapshots
     */
    public List<MeteorShowerOutputData> getShowers() {
        return showers;
    }

    /**
     * Returns the immutable new impacts from this update only.
     *
     * @return the immutable new impacts from this update only
     */
    public List<MeteorImpactOutputData> getImpacts() {
        return impacts;
    }
}
