package interface_adapter.run;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** Serializes persistence input and coalesces repeated exit clicks. */
public final class RunTaskQueue {
    private final Executor worker;
    private final Consumer<Boolean> activity;
    private int pending;
    private boolean exitPending;

    /**
     * Connects scheduling to one serial worker and an availability observer.
     *
     * @param worker non-null executor that runs tasks in submission order, one at a time
     * @param activity non-null observer of pending work, responsible for UI dispatch
     * @throws NullPointerException if a dependency is null
     */
    public RunTaskQueue(Executor worker, Consumer<Boolean> activity) {
        this.worker = Objects.requireNonNull(worker);
        this.activity = Objects.requireNonNull(activity);
    }

    /**
     * Submits a menu action only when no persistence operation is pending.
     *
     * @param action task to run off the UI thread
     */
    public synchronized void submitMenu(Runnable action) {
        if (pending == 0) {
            enqueue(action, false);
        }
    }

    /**
     * Queues one exit behind any current operation; repeated clicks share that attempt.
     *
     * @param action exit or retry task
     */
    public synchronized void submitExit(Runnable action) {
        if (!exitPending) {
            exitPending = true;
            enqueue(action, true);
        }
    }

    /**
     * Queues a lifecycle event even when a menu operation is still finishing.
     *
     * @param action system event such as a single defeat notification
     */
    public synchronized void submitEvent(Runnable action) {
        enqueue(action, false);
    }

    private void enqueue(Runnable action, boolean exit) {
        pending++;
        activity.accept(true);
        worker.execute(() -> {
            try {
                action.run();
            } finally {
                completed(exit);
            }
        });
    }

    private synchronized void completed(boolean exit) {
        pending--;
        if (exit) {
            exitPending = false;
        }
        activity.accept(pending != 0);
    }
}
