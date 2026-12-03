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
    private long nextId;
    private long visibleSubmission;
    private long lastInputWhen = Long.MIN_VALUE;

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
            case PRESS:
            case DRAG:
            case RELEASE:
            case LEAVE:
            case CANCEL:
                if (input.timeMillis >= lastInputWhen) {
                    lastInputWhen = input.timeMillis;
                    pointerEvent(input);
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

    private void pointerEvent(DrawingCaptureInputData input) {
        if (input.kind == DrawingCaptureInputData.Kind.PRESS) {
            start(input);
        } else if (input.kind == DrawingCaptureInputData.Kind.CANCEL) {
            cancel(Result.CANCELLED);
        } else if (input.kind == DrawingCaptureInputData.Kind.LEAVE) {
            cancel(Result.INTERRUPTED);
        } else if (validateSurface(input.viewport)) {
            appendOrFinish(input);
        }
    }

    private void start(DrawingCaptureInputData input) {
        if (capture != null) {
            return;
        }
        if (input.viewport == null || !input.viewport.isUsable() || !finitePosition(input)) {
            fail(Result.INVALID);
            return;
        }
        if (inside(input)) {
            visibleSubmission = NO_SUBMISSION;
            capture = new Active(input.viewport);
            capture.add(input);
            show(Result.PREVIEW, capture.preview());
            capture.dirty = false;
        }
    }

    private static boolean finitePosition(DrawingCaptureInputData input) {
        return Double.isFinite(input.horizontal) && Double.isFinite(input.vertical);
    }

    private static boolean inside(DrawingCaptureInputData input) {
        return input.horizontal >= 0 && input.vertical >= 0
                && input.horizontal < input.viewport.width()
                && input.vertical < input.viewport.height();
    }

    private boolean validateSurface(Viewport viewport) {
        if (capture == null) {
            return false;
        }
        if (viewport == null || !viewport.isUsable() || !capture.surface.sameSurface(viewport)) {
            cancel(Result.INTERRUPTED);
            return false;
        }
        return true;
    }

    private void appendOrFinish(DrawingCaptureInputData input) {
        if (!finitePosition(input)) {
            cancel(Result.INVALID);
            return;
        }
        if (!inside(input)) {
            cancel(Result.INTERRUPTED);
            return;
        }
        final boolean release = input.kind == DrawingCaptureInputData.Kind.RELEASE;
        if (!release || capture.hasNewPosition(input)) {
            if (capture.points.size() == POINT_LIMIT) {
                cancel(Result.POINT_LIMIT);
                return;
            }
            capture.add(input);
        }
        if (release) {
            finish(input.viewport);
        }
    }

    private void finish(Viewport viewport) {
        final Active finished = capture;
        capture = null;
        final Bounds bounds = finished.bounds();
        // For one continuous stroke the traced length is at least its largest axis span.
        if (!bounds.hasMinimumSpan()) {
            show(Result.EMPTY, List.of());
            return;
        }
        final DrawingSubmission submission = new DrawingSubmission(
                sessionId, ++nextId, finished.preview(), viewport, bounds);
        if (submissions.offer(submission)) {
            visibleSubmission = submission.id();
            output.present(new DrawingCaptureOutputData(Result.SUBMITTED, submission.strokes(),
                    false, sessionId, visibleSubmission));
        } else {
            fail(Result.UNAVAILABLE);
        }
    }

    private void cancel(Result result) {
        if (capture != null) {
            capture = null;
            visibleSubmission = NO_SUBMISSION;
            fail(result);
        }
    }

    private void show(Result result, List<Stroke> strokes) {
        output.present(new DrawingCaptureOutputData(result, strokes,
                capture != null));
    }

    private void fail(Result result) {
        output.presentFailure(new DrawingCaptureOutputData(result, List.of(), false));
    }

    /** Accumulates one screen-space stroke on the capture thread. */
    private static final class Active {
        private final Viewport surface;
        private final List<Point> points = new ArrayList<>();
        private boolean dirty;
        private double minX = Double.POSITIVE_INFINITY;
        private double minY = Double.POSITIVE_INFINITY;
        private double maxX = Double.NEGATIVE_INFINITY;
        private double maxY = Double.NEGATIVE_INFINITY;

        Active(Viewport surface) {
            this.surface = surface;
        }

        void add(DrawingCaptureInputData input) {
            points.add(new Point(input.horizontal, input.vertical, input.timeMillis));
            dirty = true;
            minX = Math.min(minX, input.horizontal);
            minY = Math.min(minY, input.vertical);
            maxX = Math.max(maxX, input.horizontal);
            maxY = Math.max(maxY, input.vertical);
        }

        boolean hasNewPosition(DrawingCaptureInputData input) {
            Point last = points.get(points.size() - 1);
            return input.horizontal != last.horizontal() || input.vertical != last.vertical();
        }

        List<Stroke> preview() {
            return List.of(new Stroke(points));
        }

        Bounds bounds() {
            return new Bounds(minX, minY, maxX, maxY);
        }
    }
}
