package use_case.start_run;

import use_case.shared.RunStorageException;
import use_case.shared.SavedRunRemovalInterface;

/** Supplies the unfinished-save operations needed before starting a new run. */
public interface NewRunDataAccessInterface extends SavedRunRemovalInterface {
    /**
     * Checks for any saved data, even data that cannot be loaded for continuation.
     * Does not create or modify anything.
     *
     * @return true if an unfinished save exists
     * @throws RunStorageException if presence cannot be determined reliably
     */
    boolean hasSavedProgress() throws RunStorageException;
}
