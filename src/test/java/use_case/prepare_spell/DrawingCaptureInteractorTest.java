package use_case.prepare_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInputData.Kind;
import use_case.prepare_spell.DrawingCaptureOutputData.Result;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Checks the drawing behavior at this layer. */
class DrawingCaptureInteractorTest {
    private static final Viewport SURFACE = new Viewport(100, 80, 1, 1, 0, 0, 1, 1);
    private final List<DrawingSubmission> submissions = new ArrayList<>();
    private final Recorder results = new Recorder();
    private final DrawingCaptureInteractor capture =
            new DrawingCaptureInteractor(results, drawing -> submissions.add(drawing));
    private long clock;

    @Test
    void releaseIncludesItsFinalPointAndUsesTheDisplayedViewportOnce() {
        send(Kind.PRESS, 10, 12);
        send(Kind.PRESS, 80, 70);
        send(Kind.DRAG, 20, 22);
        assertTrue(submissions.isEmpty());
        capture.execute(DrawingCaptureInputData.event(Kind.RELEASE,
                new Viewport(100, 80, 1, 1, 100, 200, 2, 3), 40, 42, ++clock));
        send(Kind.RELEASE, 55, 60);
        final DrawingSubmission drawing = submissions.get(0);
        assertEquals(1, submissions.size());
        assertEquals(1, drawing.strokes().size());
        assertEquals(3, drawing.strokes().get(0).points().size());
        assertEquals(10, drawing.bounds().minX());
        assertEquals(12, drawing.bounds().minY());
        assertEquals(40, drawing.bounds().maxX());
        assertEquals(42, drawing.bounds().maxY());
        assertEquals(150, drawing.aim().horizontal());
        assertEquals(281, drawing.aim().vertical());
        assertEquals(100, drawing.viewport().worldX());
        assertEquals(200, drawing.viewport().worldY());
        assertEquals(2, drawing.viewport().worldPerX());
        assertEquals(3, drawing.viewport().worldPerY());
        assertEquals(Result.SUBMITTED, results.last.result());
    }

    @Test
    void tinyDragsEndQuietlyAndPreserveFirstSubmissionId() {
        send(Kind.PRESS, 1, 1);
        send(Kind.RELEASE, 1, 1);
        assertEquals(Result.EMPTY, results.last.result());
        send(Kind.PRESS, 1, 1);
        send(Kind.DRAG, 6, 6);
        send(Kind.RELEASE, 1, 1);
        assertEquals(Result.EMPTY, results.last.result());
        assertFalse(results.failure);
        assertTrue(submissions.isEmpty());
        send(Kind.PRESS, 1, 1);
        send(Kind.DRAG, 7, 1);
        send(Kind.RELEASE, 7, 1);
        assertEquals(1, submissions.get(0).id());
        assertEquals(2, submissions.get(0).strokes().get(0).points().size());
    }

    @Test
    void cancellationRejectsOrphanEventsButAcceptsTheNextFreshPress() {
        for (Kind reason : List.of(Kind.CANCEL, Kind.INTERRUPT, Kind.LEAVE)) {
            send(Kind.PRESS, 20, 20);
            send(Kind.DRAG, 40, 40);
            send(reason, 105, 20);
            assertTrue(results.failure);
            assertTrue(results.last.strokes().isEmpty());
            send(Kind.DRAG, 30, 30);
            send(Kind.RELEASE, 30, 30);
            assertTrue(submissions.isEmpty());
        }
        send(Kind.PRESS, 5, 5);
        send(Kind.INTERRUPT, 0, 0);
        // The release may have happened in another window.
        send(Kind.PRESS, 30, 30);
        capture.execute(DrawingCaptureInputData.event(Kind.RELEASE, SURFACE, 5, 5, clock - 1));
        assertTrue(submissions.isEmpty());
        send(Kind.RELEASE, 40, 40);
        assertEquals(1, submissions.size());
    }

    @Test
    void resizeAndDisplayScaleInterruptEvenOnTheReleaseEvent() {
        final Viewport smaller = new Viewport(90, 80, 1, 1, 0, 0, 1, 1);
        final Viewport scaled = new Viewport(100, 80, 2, 2, 0, 0, 1, 1);
        for (Viewport changed : List.of(smaller, scaled)) {
            for (Kind event : List.of(Kind.REFRESH, Kind.RELEASE)) {
                send(Kind.PRESS, 10, 10);
                capture.execute(DrawingCaptureInputData.event(event, changed, 30, 30, ++clock));
                assertEquals(Result.INTERRUPTED, results.last.result());
            }
        }
        assertTrue(submissions.isEmpty());
    }

    @Test
    void invalidAndOverLimitCapturesFailWithoutPartialDelivery() {
        capture.execute(DrawingCaptureInputData.event(Kind.PRESS, null, 0, 0, ++clock));
        assertEquals(Result.INVALID, results.last.result());
        send(Kind.PRESS, 1, 1);
        send(Kind.DRAG, Double.NaN, 5);
        assertEquals(Result.INVALID, results.last.result());
        send(Kind.PRESS, 0, 0);
        for (int index = 0; index < 50_000; index++) {
            send(Kind.DRAG, 1, 1);
        }
        assertEquals(Result.POINT_LIMIT, results.last.result());
        send(Kind.RELEASE, 20, 20);
        assertTrue(submissions.isEmpty());
    }

    @Test
    void ignoresOutsidePressAndCancelsIfDragOrReleaseIsOutside() {
        send(Kind.PRESS, 100, 20);
        send(Kind.DRAG, 20, 20);
        send(Kind.RELEASE, 10, 10);
        assertTrue(submissions.isEmpty());
        for (Kind event : List.of(Kind.DRAG, Kind.RELEASE)) {
            send(Kind.PRESS, 20, 20);
            send(event, -1, 20);
            assertEquals(Result.INTERRUPTED, results.last.result());
            send(Kind.RELEASE, 30, 30);
        }
        assertTrue(submissions.isEmpty());
    }

    @Test
    void queueRefusalAndCorrelatedFailureGoThroughFailureBoundary() {
        final DrawingCaptureInteractor refusing =
                new DrawingCaptureInteractor(results, drawing -> false);
        refusing.execute(DrawingCaptureInputData.event(Kind.PRESS, SURFACE, 5, 5, 1));
        refusing.execute(DrawingCaptureInputData.event(Kind.RELEASE, SURFACE, 15, 5, 2));
        assertEquals(Result.UNAVAILABLE, results.last.result());
        assertTrue(results.failure);

        send(Kind.PRESS, 4, 4);
        send(Kind.RELEASE, 14, 4);
        capture.execute(DrawingCaptureInputData.deliveryFailed(submissions.get(0).id()));
        assertEquals(Result.DELIVERY_FAILED, results.last.result());
        send(Kind.PRESS, 5, 5);
        send(Kind.RELEASE, 15, 5);
        send(Kind.PRESS, 6, 6);
        capture.execute(DrawingCaptureInputData.deliveryFailed(submissions.get(1).id()));
        assertEquals(Result.PREVIEW, results.last.result());
        assertFalse(results.failure);
    }

    private void send(Kind kind, double x, double y) {
        capture.execute(DrawingCaptureInputData.event(kind, SURFACE, x, y, ++clock));
    }

    private static final class Recorder implements DrawingCaptureOutputBoundary {
        private DrawingCaptureOutputData last;
        private boolean failure;

        @Override
        public void present(DrawingCaptureOutputData output) {
            last = output;
            failure = false;
        }

        @Override
        public void presentFailure(DrawingCaptureOutputData output) {
            last = output;
            failure = true;
        }
    }
}
