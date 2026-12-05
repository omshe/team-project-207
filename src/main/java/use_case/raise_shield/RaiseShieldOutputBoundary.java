package use_case.raise_shield;

/** Receives the shield's state after each tick. Implemented by the presenter. */
public interface RaiseShieldOutputBoundary {
    /**
     * Receives the shield's state after one tick. Called once per tick, on the game-loop thread.
     * Implementations prepare it for display and must not change the game.
     *
     * @param outputData whether the shield is up, how long it stays broken, and when it last
     *                   absorbed an attack; never null
     */
    void present(RaiseShieldOutputData outputData);
}
