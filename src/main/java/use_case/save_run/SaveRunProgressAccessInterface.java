package use_case.save_run;

import entity.RunProgress;
import java.util.Optional;

/** Supplies a consistent snapshot of the current run without reading display state. */
public interface SaveRunProgressAccessInterface {
    /**
     * Captures the current run at a safe point between gameplay updates.
     * The wave, health, and time must describe the same instant. This read changes no state.
     * The caller must arrange access on the simulation thread or while it is quiescent.
     *
     * @return current progress, including zero health after defeat, or empty before a run starts
     */
    Optional<RunProgress> getCurrentProgress();
}
