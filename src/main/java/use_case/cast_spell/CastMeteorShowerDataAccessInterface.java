package use_case.cast_spell;

import entity.MeteorShower;
import entity.Player;

/** Supplies only player validation, the active-shower check and insertion to accept a shower. */
public interface CastMeteorShowerDataAccessInterface {
    /**
     * Returns the session player shared with movement and combat.
     *
     * @return the non-null live player entity, for game-loop access only
     */
    Player getPlayer();

    /**
     * Reports whether a shower cast earlier is still falling: stored and not yet removed when
     * it expires. This changes nothing.
     *
     * @return true while any cast shower is still active
     */
    boolean hasActiveMeteorShower();

    /**
     * Stores one accepted shower on the game-loop thread.
     *
     * @param shower non-null shower to add once
     */
    void addMeteorShower(MeteorShower shower);
}
