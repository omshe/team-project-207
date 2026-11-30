package data_access;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.DrawingSubmissionDataAccessInterface;

/** Bounded FIFO shared by one capture thread and one background consumer. */
public final class InMemoryDrawingDataAccessObject implements DrawingSubmissionDataAccessInterface {
    private static final int WAITING_LIMIT = 4;
    private final Deque<DrawingSubmission> pending = new ArrayDeque<>();
    private boolean closed;

    @Override
    public synchronized boolean offer(DrawingSubmission submission) {
        Objects.requireNonNull(submission);
        if (closed || pending.size() >= WAITING_LIMIT) {
            return false;
        }
        pending.addLast(submission);
        notifyAll();
        return true;
    }

    /**
     * Waits on a background thread for the oldest queued drawing or shutdown.
     *
     * @return the next drawing, or null after shutdown
     * @throws InterruptedException if the consumer is interrupted while waiting
     */
    public synchronized DrawingSubmission take() throws InterruptedException {
        while (!closed && pending.isEmpty()) {
            wait();
        }
        return pending.pollFirst();
    }

    /** Closes admission, discards waiting entries and releases the waiting worker. */
    public synchronized void close() {
        closed = true;
        pending.clear();
        notifyAll();
    }
}
