package use_case.prepare_spell;

/** Describes one capture event with logical coordinates and input clock time when applicable. */
public final class DrawingCaptureInputData {
    /** Distinguishes input roles without leaking framework key or button codes. */
    public enum Kind {
        ARM, SUBMIT, PRESS, DRAG, RELEASE, LEAVE, CANCEL, INTERRUPT, REFRESH, DELIVERY_FAILED
    }

    final Kind kind;
    final DrawingSubmission.Viewport viewport;
    final double horizontal;
    final double vertical;
    final long timeMillis;
    final long submissionId;

    DrawingCaptureInputData(Kind kind, DrawingSubmission.Viewport viewport, double x,
                            double y, long timeMillis, long submissionId) {
        this.kind = kind;
        this.viewport = viewport;
        this.horizontal = x;
        this.vertical = y;
        this.timeMillis = timeMillis;
        this.submissionId = submissionId;
    }

    /**
     * Builds an input notification.
     *
     * @param kind semantic role
     * @param viewport current mapping for arm, submit, pointer and refresh events
     * @param x surface x for pointer samples
     * @param y surface y for pointer samples
     * @param timeMillis input time for arm, submit and pointer events
     * @return immutable notification
     */
    public static DrawingCaptureInputData event(Kind kind, DrawingSubmission.Viewport viewport,
                                                double x, double y, long timeMillis) {
        return new DrawingCaptureInputData(kind, viewport, x, y, timeMillis, 0);
    }

    /**
     * Reports a late delivery failure with its correlation ID.
     *
     * @param id ID of the failed submission
     * @return immutable failure notification
     */
    public static DrawingCaptureInputData deliveryFailed(long id) {
        return new DrawingCaptureInputData(Kind.DELIVERY_FAILED, null, 0, 0, 0, id);
    }
}
