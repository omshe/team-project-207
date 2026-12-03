package use_case.cast_spell;

/**
 * Entry point for an accepted spell effect, called on the game-loop thread.
 */
public interface CastSpellInputBoundary {

    /**
     * Processes one request using the registered spell's effect rules. A selected handler
     * presents one accepted cast or one expected rejection. Rejection changes no gameplay
     * state and emits no effect events. Direction validation is spell-specific.
     * Each non-null request produces exactly one success or failure output-boundary call.
     *
     * @param inputData the non-null spell and fixed world aim point
     * @throws NullPointerException if inputData is null
     */
    void execute(CastSpellInputData inputData);
}
