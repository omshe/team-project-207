package use_case.cast_spell;

import entity.MeteorShower;
import entity.Player;

/** Supplies only player validation and insertion needed to accept a shower. */
public interface CastMeteorShowerDataAccessInterface {
    /**
     * Returns the session player shared with movement and combat.
     *
     * @return the non-null live player entity, for game-loop access only
     */
    Player getPlayer();

    /**
     * Stores one accepted shower on the game-loop thread.
     *
     * @param shower non-null shower to add once
     */
    void addMeteorShower(MeteorShower shower);
}
