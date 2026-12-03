package use_case.cast_spell;

/** Advances scheduled Meteor Shower gameplay once on the game-loop thread. */
@FunctionalInterface
public interface UpdateMeteorShowersInputBoundary {
    /** Processes due impacts and publishes a snapshot; defeated-player updates remain frozen. */
    void execute();
}
