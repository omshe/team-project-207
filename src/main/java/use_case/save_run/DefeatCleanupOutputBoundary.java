package use_case.save_run;

/** Reports whether a defeated run's old continuation data was removed. */
public interface DefeatCleanupOutputBoundary {
    /** Clears any cleanup error without replacing the game's result presentation. */
    void prepareSuccessView();

    /**
     * Displays a removal failure and offers a retry; does not claim that progress was cleared.
     *
     * @param message explanation of the failure
     */
    void prepareFailView(String message);
}
