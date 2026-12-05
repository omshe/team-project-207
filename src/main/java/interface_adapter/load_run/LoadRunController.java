package interface_adapter.load_run;

import java.util.Objects;
import use_case.load_run.LoadRunInputBoundary;
import use_case.load_run.LoadRunInputData;

/** Converts a load request into input for the use case. */
public final class LoadRunController {
    private final LoadRunInputBoundary inputBoundary;

    /**
     * Connects requests to the use case.
     *
     * @param inputBoundary non-null recipient of requests
     * @throws NullPointerException if inputBoundary is null
     */
    public LoadRunController(LoadRunInputBoundary inputBoundary) {
        this.inputBoundary = Objects.requireNonNull(inputBoundary);
    }

    /** Requests a load; results arrive through the output boundary. */
    public void load() {
        inputBoundary.execute(new LoadRunInputData());
    }
}
