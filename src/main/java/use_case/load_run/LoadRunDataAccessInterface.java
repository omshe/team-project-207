package use_case.load_run;

import entity.RunProgress;
import java.util.Optional;

/** Reads unfinished progress without altering storage or live gameplay. */
public interface LoadRunDataAccessInterface {
    /**
     * Reads the entire saved snapshot and validates its format and required values.
     * Malformed values and unsupported formats must become a loading failure.
     * A missing save is a normal empty result. Reading never deletes or consumes a save.
     *
     * @return validated progress, including zero health after defeat, or empty if none exists
     * @throws LoadRunException if saved progress is unreadable, malformed, or incompatible
     */
    Optional<RunProgress> load() throws LoadRunException;
}
