package interface_adapter.save_run;

import java.util.Objects;
import use_case.save_run.SaveRunInputBoundary;
import use_case.save_run.SaveRunInputData;

/** Converts a save request into input for the use case. */
public final class SaveRunController {
    private final SaveRunInputBoundary inputBoundary;

    /**
     * Connects requests to the use case.
     *
     * @param inputBoundary non-null recipient of requests
     * @throws NullPointerException if inputBoundary is null
     */
    public SaveRunController(SaveRunInputBoundary inputBoundary) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
    }

    /** Requests a save; results arrive through the output boundary. */
    public void save() {
        inputBoundary.execute(new SaveRunInputData());
    }
}
