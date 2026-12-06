package use_case.shared;

import entity.RunProgress;
import java.util.Optional;

/** Stops session updates and captures a consistent progress snapshot. */
public interface RunFreezeInterface {
    /**
     * Stops input and waits for the current tick before freezing time and reading progress.
     * Repeated calls leave the run frozen. An unused menu has no progress.
     *
     * @return the frozen run, or empty if no run has started
     * @throws RunSessionException if a consistent snapshot cannot be obtained
     */
    Optional<RunProgress> freeze() throws RunSessionException;
}
