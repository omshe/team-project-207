package interface_adapter.run;

import use_case.load_run.LoadRunInputBoundary;
import use_case.load_run.LoadRunInputData;
import use_case.retry_run.RetryRunInputBoundary;
import use_case.save_run.DefeatCleanupInputBoundary;
import use_case.save_run.ExitRunInputBoundary;
import use_case.start_run.NewRunInputBoundary;
import use_case.start_run.NewRunInputData;

/** Converts persistence menu choices into serialized use-case requests. */
public final class RunMenuController {
    private final RunTaskQueue tasks;
    private final NewRunInputBoundary newRun;
    private final LoadRunInputBoundary availability;
    private final LoadRunInputBoundary continuation;
    private final ExitRunInputBoundary exit;
    private final DefeatCleanupInputBoundary cleanup;
    private final RetryRunInputBoundary retry;

    /**
     * Connects menu controls to persistence use cases.
     *
     * @param tasks serial task dispatcher
     * @param newRun fresh-run input boundary
     * @param availability read-only saved-progress inspection
     * @param continuation fresh-session continuation
     * @param exit automatic saving and exit
     * @param cleanup defeated-save removal
     * @param retry fresh run in place of a defeated one
     */
    public RunMenuController(RunTaskQueue tasks, NewRunInputBoundary newRun,
                            LoadRunInputBoundary availability, LoadRunInputBoundary continuation,
                            ExitRunInputBoundary exit, DefeatCleanupInputBoundary cleanup,
                            RetryRunInputBoundary retry) {
        this.tasks = tasks;
        this.newRun = newRun;
        this.availability = availability;
        this.continuation = continuation;
        this.exit = exit;
        this.cleanup = cleanup;
        this.retry = retry;
    }

    /** Requests a fresh run without granting replacement consent. */
    public void newRun() {
        tasks.submitMenu(() -> newRun.execute(new NewRunInputData(false)));
    }

    /** Forwards explicit consent to replace unfinished progress. */
    public void confirmNewRun() {
        tasks.submitMenu(() -> newRun.execute(new NewRunInputData(true)));
    }

    /** Refreshes Continue availability; also cancels the visible replacement prompt. */
    public void refresh() {
        tasks.submitMenu(() -> availability.execute(new LoadRunInputData()));
    }

    /** Requests validation and activation of a saved run. */
    public void continueRun() {
        tasks.submitMenu(() -> continuation.execute(new LoadRunInputData()));
    }

    /** Requests saving and exit, or retries the previous failed exit. */
    public void exit() {
        tasks.submitExit(() -> exit.execute());
    }

    /** Queues cleanup of the confirmed defeat even if a menu task is finishing. */
    public void runDefeated() {
        tasks.submitEvent(() -> cleanup.execute());
    }

    /** Requests a fresh run in place of the defeated one, after any pending persistence work. */
    public void retryRun() {
        tasks.submitMenu(() -> retry.execute());
    }

    /** Retries failed defeated-save removal. */
    public void retryCleanup() {
        tasks.submitMenu(() -> cleanup.execute());
    }
}
