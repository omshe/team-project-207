package use_case.load_run;

import entity.RunProgress;

/** Prepares a fresh gameplay session from validated continuation data. */
public interface RunRestorationInterface {
    /**
     * Builds a fresh player at the normal spawn, a pending saved wave, and isolated combat state.
     * Preserves identity, health, and active time without granting a clear reward.
     * Preparation does not start gameplay. Failure leaves the active run unchanged and exposes
     * no partially prepared replacement.
     *
     * @param progress non-null validated progress of a living run
     * @throws LoadRunException if the starting position or session cannot be prepared
     */
    void prepare(RunProgress progress) throws LoadRunException;
}
