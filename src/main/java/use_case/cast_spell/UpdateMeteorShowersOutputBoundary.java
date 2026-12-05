package use_case.cast_spell;

/** Receives immutable Meteor state without exposing the rendering implementation inward. */
@FunctionalInterface
public interface UpdateMeteorShowersOutputBoundary {
    /**
     * Publishes the current snapshot and only the impacts newly resolved by this update.
     *
     * @param outputData non-null immutable values without live entity references
     */
    void present(UpdateMeteorShowersOutputData outputData);
}
