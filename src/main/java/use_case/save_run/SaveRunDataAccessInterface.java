package use_case.save_run;

import entity.RunProgress;

/** Stores the single unfinished run without changing live gameplay. */
public interface SaveRunDataAccessInterface {
    /**
     * Replaces unfinished progress only after the complete replacement is stored successfully.
     * On failure, the previous valid save remains intact. Repeating a save replaces the same
     * slot; it never adds a finished-run result. Calls must be serialized by the caller.
     *
     * @param progress non-null validated progress of a living run
     * @throws SaveRunException if the replacement cannot be stored completely
     */
    void save(RunProgress progress) throws SaveRunException;
}
