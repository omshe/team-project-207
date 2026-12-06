package use_case.cast_spell;

import entity.MeteorShower;
import java.util.List;

/** Supplies only active-shower storage; enemy access uses the existing targeting port. */
public interface UpdateMeteorShowersDataAccessInterface {
    /**
     * Returns a stable snapshot whose shower entities remain live on the game-loop thread.
     *
     * @return an unmodifiable list in cast insertion order
     */
    List<MeteorShower> getMeteorShowers();

    /**
     * Removes an expired shower by object identity.
     *
     * @param shower the exact stored instance
     * @return true if the instance was present and removed
     */
    boolean removeMeteorShower(MeteorShower shower);
}
