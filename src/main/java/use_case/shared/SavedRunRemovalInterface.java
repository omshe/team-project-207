package use_case.shared;

/** Removes the one unfinished run without affecting completed-run history. */
public interface SavedRunRemovalInterface {
    /**
     * Removes unfinished progress. An already missing save counts as success.
     * Calls must be serialized with saving and loading.
     *
     * @throws RunStorageException if removal cannot be completed
     */
    void clear() throws RunStorageException;
}
