package use_case.prepare_spell;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import use_case.prepare_spell.DrawingCaptureOutputData.Result;
import use_case.prepare_spell.DrawingSubmission.Bounds;
import use_case.prepare_spell.DrawingSubmission.Point;
import use_case.prepare_spell.DrawingSubmission.Stroke;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Applies the single Prepare a Spell capture lifecycle on its owning input thread. */
public final class DrawingCaptureInteractor implements DrawingCaptureInputBoundary {
    private static final AtomicLong SESSION_IDS = new AtomicLong();
    private static final int POINT_LIMIT = 50_000;
    private static final long NO_SUBMISSION = 0;

    private final DrawingCaptureOutputBoundary output;
    private final DrawingSubmissionDataAccessInterface submissions;
    private final long sessionId = SESSION_IDS.incrementAndGet();
    private Active capture;
    private boolean awaitingRelease;
    private long nextId;
    private long visibleSubmission;
    private long lastKeyWhen = Long.MIN_VALUE;

    /**
     * Connects capture to presentation and nonblocking delivery.
     *
     * @param output recipient of capture outcomes
     * @param submissions admission port for completed drawings
     * @throws NullPointerException if a collaborator is null
     */
    public DrawingCaptureInteractor(DrawingCaptureOutputBoundary output,
                                    DrawingSubmissionDataAccessInterface submissions) {
        this.output = Objects.requireNonNull(output);
        this.submissions = Objects.requireNonNull(submissions);
    }

    @Override
    public void execute(DrawingCaptureInputData input) {
        switch (input.kind) {
            case ARM:
                arm(input);
                break;
            case SUBMIT:
                submit(input);
                break;
            case PRESS:
            case DRAG:
            case RELEASE:
            case LEAVE:
                pointer(input);
                break;
            case CANCEL:
                if (capture != null && input.timeMillis >= capture.lastPointerWhen) {
                    cancel(Result.CANCELLED);
                }
                break;
            case INTERRUPT:
                cancel(Result.INTERRUPTED);
                break;
            case DELIVERY_FAILED:
                if (visibleSubmission != NO_SUBMISSION
                        && visibleSubmission == input.submissionId) {
                    visibleSubmission = NO_SUBMISSION;
                    fail(Result.DELIVERY_FAILED);
                }
                break;
            case REFRESH:
            default:
                if (validateSurface(input.viewport) && capture.dirty) {
                    capture.dirty = false;
                    show(Result.PREVIEW, capture.preview());
                }
                break;
        }
    }

    private void arm(DrawingCaptureInputData input) {
        if (capture != null || awaitingRelease || input.timeMillis < lastKeyWhen) {
            return;
        }
        lastKeyWhen = input.timeMillis;
        visibleSubmission = NO_SUBMISSION;
        if (input.viewport == null || !input.viewport.isUsable()) {
            awaitingRelease = true;
            fail(Result.INVALID);
            return;
        }
        capture = new Active(input.viewport, input.timeMillis);
        show(Result.ARMED, List.of());
    }

    private void submit(DrawingCaptureInputData input) {
        if (input.timeMillis < lastKeyWhen) {
            return;
        }
        lastKeyWhen = input.timeMillis;
        if (awaitingRelease) {
            awaitingRelease = false;
            show(Result.REARMED, List.of());
            return;
        }
        if (capture == null) {
            return;
        }
        if (input.timeMillis < capture.lastPointerWhen) {
            return;
        }
        if (!matchesSurface(input.viewport)) {
            cancel(Result.INTERRUPTED_ON_RELEASE);
            awaitingRelease = false;
            return;
        }
        final Active finished = capture;
        capture = null;
        if (finished.count == 0) {
            show(Result.EMPTY, List.of());
            return;
        }
        finished.endStroke();
        final DrawingSubmission submission = new DrawingSubmission(
                sessionId, ++nextId, finished.closed, input.viewport, finished.bounds());
        if (submissions.offer(submission)) {
            visibleSubmission = submission.id();
            output.present(new DrawingCaptureOutputData(Result.SUBMITTED, submission.strokes(),
                    false, sessionId, visibleSubmission));
        } else {
            fail(Result.UNAVAILABLE);
        }
    }

    private boolean validateSurface(Viewport viewport) {
        if (capture == null) {
            return false;
        }
        if (!matchesSurface(viewport)) {
            cancel(Result.INTERRUPTED);
            return false;
        }
        return true;
    }

    private boolean matchesSurface(Viewport viewport) {
        return viewport != null && viewport.isUsable() && capture.surface.sameSurface(viewport);
    }

    private void pointer(DrawingCaptureInputData input) {
        if (capture == null || input.timeMillis < capture.lastPointerWhen
                || !validateSurface(input.viewport)) {
            return;
        }
        if (input.kind == DrawingCaptureInputData.Kind.LEAVE) {
            if (capture.open != null) {
                cancel(Result.INTERRUPTED);
            }
            return;
        }
        final boolean press = input.kind == DrawingCaptureInputData.Kind.PRESS;
        if (press == (capture.open != null)) {
            return;
        }
        if (!Double.isFinite(input.horizontal) || !Double.isFinite(input.vertical)) {
            cancel(Result.INVALID);
            return;
        }
        if (input.horizontal < 0 || input.vertical < 0
                || input.horizontal >= capture.surface.width()
                || input.vertical >= capture.surface.height()) {
            if (!press) {
                cancel(Result.INTERRUPTED);
            }
            return;
        }
        capture.lastPointerWhen = input.timeMillis;
        if (press) {
            capture.open = new ArrayList<>();
        }
        final boolean release = input.kind == DrawingCaptureInputData.Kind.RELEASE;
        if (!release || capture.hasNewPosition(input)) {
            if (capture.count == POINT_LIMIT) {
                cancel(Result.POINT_LIMIT);
                return;
            }
            capture.add(new Point(input.horizontal, input.vertical, input.timeMillis));
        }
        if (release) {
            capture.endStroke();
        }
    }

    private void cancel(Result result) {
        if (capture != null) {
            capture = null;
            awaitingRelease = true;
            visibleSubmission = NO_SUBMISSION;
            fail(result);
        }
    }

    private void show(Result result, List<Stroke> strokes) {
        output.present(new DrawingCaptureOutputData(result, strokes,
                capture != null && capture.open != null));
    }

    private void fail(Result result) {
        output.presentFailure(new DrawingCaptureOutputData(result, List.of(), false));
    }

    /** Owned by capture only. Published strokes are copied once and then shared immutably. */
    private static final class Active {
        private final Viewport surface;
        private final List<Stroke> closed = new ArrayList<>();
        private List<Point> open;
        private int count;
        private long lastPointerWhen;
        private boolean dirty;
        private double minX = Double.POSITIVE_INFINITY;
        private double minY = Double.POSITIVE_INFINITY;
        private double maxX = Double.NEGATIVE_INFINITY;
        private double maxY = Double.NEGATIVE_INFINITY;

        Active(Viewport surface, long startedAt) {
            this.surface = surface;
            lastPointerWhen = startedAt;
        }

        void add(Point point) {
            open.add(point);
            count++;
            dirty = true;
            minX = Math.min(minX, point.horizontal());
            minY = Math.min(minY, point.vertical());
            maxX = Math.max(maxX, point.horizontal());
            maxY = Math.max(maxY, point.vertical());
        }

        boolean hasNewPosition(DrawingCaptureInputData input) {
            Point last = open.get(open.size() - 1);
            return input.horizontal != last.horizontal() || input.vertical != last.vertical();
        }

        void endStroke() {
            if (open != null) {
                closed.add(new Stroke(open));
                open = null;
                dirty = true;
            }
        }

        List<Stroke> preview() {
            final List<Stroke> strokes = new ArrayList<>(closed);
            if (open != null) {
                strokes.add(new Stroke(open));
            }
            return strokes;
        }

        Bounds bounds() {
            return new Bounds(minX, minY, maxX, maxY);
        }
    }
}
