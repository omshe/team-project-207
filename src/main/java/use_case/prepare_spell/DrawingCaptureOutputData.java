package use_case.prepare_spell;

import java.util.List;

/** Immutable capture outcome and the original paths relevant to that outcome. */
public final class DrawingCaptureOutputData {
    /** Codes shared by the interactor and its presenter. */
    public enum Result {
        ARMED, PREVIEW, EMPTY, SUBMITTED, REARMED, CANCELLED, INTERRUPTED,
        INTERRUPTED_ON_RELEASE, INVALID, POINT_LIMIT, UNAVAILABLE, DELIVERY_FAILED
    }

    private final boolean penDown;
    private final Result result;
    private final List<DrawingSubmission.Stroke> strokes;

    DrawingCaptureOutputData(Result result, List<DrawingSubmission.Stroke> strokes,
                             boolean penDown) {
        this.penDown = penDown;
        this.result = result;
        this.strokes = List.copyOf(strokes);
    }

    /**
     * Returns whether a stroke is currently being drawn.
     *
     * @return whether a stroke is currently being drawn
     */
    public boolean penDown() {
        return penDown;
    }

    /**
     * Returns capture outcome.
     *
     * @return capture outcome
     */
    public Result result() {
        return result;
    }

    /**
     * Returns immutable paths for live preview or a submitted gesture.
     *
     * @return immutable paths for live preview or a submitted gesture
     */
    public List<DrawingSubmission.Stroke> strokes() {
        return strokes;
    }
}
