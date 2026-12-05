package use_case.start_run;

import use_case.shared.RunSessionException;

/** Prepares isolated initial gameplay without changing an active run or stored progress. */
public interface NewRunPreparationInterface {
    /**
     * Prepares all entities and presentation needed to activate a fresh run.
     * Does not start gameplay or its timer.
     *
     * @throws RunSessionException if preparation fails
     */
    void prepareNewRun() throws RunSessionException;
}
