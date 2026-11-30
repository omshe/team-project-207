package use_case.prepare_spell;

/** Nonblocking admission boundary owned by drawing capture. */
public interface DrawingSubmissionDataAccessInterface {
    /**
     * Tries to queue one immutable submission for delivery.
     *
     * @param submission completed gesture
     * @return true if admitted, false if no capacity or delivery is closed
     */
    boolean offer(DrawingSubmission submission);
}
