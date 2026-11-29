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
    void multipleStrokesSubmitOnceAndFreezeReleaseViewportAim() {
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 10, 12);
        send(Kind.DRAG, 20, 22);
        send(Kind.RELEASE, 22, 24);
        send(Kind.ARM, 0, 0);
        send(Kind.LEAVE, 100, 10);
        send(Kind.PRESS, 40, 42);
        send(Kind.DRAG, 50, 52);
        assertTrue(submissions.isEmpty());
        capture.execute(DrawingCaptureInputData.event(Kind.SUBMIT,
                new Viewport(100, 80, 1, 1, 100, 200, 2, 3), 0, 0, ++clock));
        send(Kind.RELEASE, 55, 60);
        send(Kind.SUBMIT, 0, 0);

        assertEquals(1, submissions.size());
        final DrawingSubmission drawing = submissions.get(0);
        assertEquals(2, drawing.strokes().size());
        assertEquals(3, drawing.strokes().get(0).points().size());
        assertEquals(2, drawing.strokes().get(1).points().size());
        assertEquals(10, drawing.bounds().minX());
        assertEquals(12, drawing.bounds().minY());
        assertEquals(50, drawing.bounds().maxX());
        assertEquals(52, drawing.bounds().maxY());
        assertEquals(160, drawing.aim().horizontal());
        assertEquals(296, drawing.aim().vertical());
        assertEquals(100, drawing.viewport().worldX());
        assertEquals(200, drawing.viewport().worldY());
        assertEquals(2, drawing.viewport().worldPerX());
        assertEquals(3, drawing.viewport().worldPerY());
        assertEquals(Result.SUBMITTED, results.last.result());
    }

    @Test
    void emptyAndRightAfterNewArmStaleEventsDoNotCreateInk() {
        send(Kind.ARM, 0, 0);
        send(Kind.SUBMIT, 0, 0);
        assertEquals(Result.EMPTY, results.last.result());
        send(Kind.ARM, 0, 0);
        capture.execute(DrawingCaptureInputData.event(Kind.PRESS, SURFACE, 1, 1, clock - 1));
        capture.execute(DrawingCaptureInputData.event(Kind.SUBMIT, SURFACE, 0, 0, clock - 1));
        send(Kind.DRAG, 8, 8);
        send(Kind.RELEASE, 8, 8);
        send(Kind.SUBMIT, 0, 0);
        assertTrue(submissions.isEmpty());
    }

    @Test
    void cancellationRequiresReleaseBeforeFreshCapture() {
        for (Kind reason : List.of(Kind.CANCEL, Kind.INTERRUPT, Kind.LEAVE)) {
            send(Kind.ARM, 0, 0);
            send(Kind.PRESS, 20, 20);
            send(Kind.REFRESH, 0, 0);
            assertTrue(results.last.penDown());
            send(reason, 105, 20);
            assertTrue(results.failure);
            assertTrue(results.last.strokes().isEmpty());
            send(Kind.ARM, 0, 0);
            send(Kind.PRESS, 30, 30);
            send(Kind.SUBMIT, 0, 0);
            assertEquals(Result.REARMED, results.last.result());
            assertTrue(submissions.isEmpty());
        }
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 30, 30);
        send(Kind.RELEASE, 30, 30);
        send(Kind.SUBMIT, 0, 0);
        assertEquals(1, submissions.get(0).strokes().get(0).points().size());
    }

    @Test
    void resizeAndDisplayScaleInterruptBeforeSubmission() {
        final List<Viewport> changedSurfaces = List.of(
                new Viewport(90, 80, 1, 1, 0, 0, 1, 1),
                new Viewport(100, 80, 2, 2, 0, 0, 1, 1));
        for (Viewport changed : changedSurfaces) {
            send(Kind.ARM, 0, 0);
            send(Kind.PRESS, 10, 10);
            capture.execute(DrawingCaptureInputData.event(Kind.REFRESH, changed, 0, 0, clock));
            assertEquals(Result.INTERRUPTED, results.last.result());
            send(Kind.SUBMIT, 0, 0);
        }
        assertTrue(submissions.isEmpty());
    }

    @Test
    void invalidAndOverLimitCapturesFailWithoutPartialDelivery() {
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, Double.NaN, 5);
        assertEquals(Result.INVALID, results.last.result());
        send(Kind.SUBMIT, 0, 0);
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 0, 0);
        for (int index = 0; index < 50_000; index++) {
            send(Kind.DRAG, 1, 1);
        }
        assertEquals(Result.POINT_LIMIT, results.last.result());
        send(Kind.SUBMIT, 0, 0);
        assertTrue(submissions.isEmpty());
    }

    @Test
    void outsidePressIsIgnoredButAnActiveStrokeCannotCrossTheBoundary() {
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 100, 20);
        send(Kind.SUBMIT, 0, 0);
        assertEquals(Result.EMPTY, results.last.result());
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 20, 20);
        send(Kind.DRAG, -1, 20);
        assertEquals(Result.INTERRUPTED, results.last.result());
        send(Kind.SUBMIT, 0, 0);
        assertTrue(submissions.isEmpty());
    }

    @Test
    void invalidViewportAndReleaseTimeResizeCancelWithoutSubmitting() {
        capture.execute(DrawingCaptureInputData.event(Kind.ARM, null, 0, 0, ++clock));
        assertEquals(Result.INVALID, results.last.result());
        send(Kind.SUBMIT, 0, 0);
        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 10, 10);
        send(Kind.DRAG, 14, 16);
        capture.execute(DrawingCaptureInputData.event(Kind.SUBMIT, SURFACE, 0, 0, clock - 1));
        assertTrue(submissions.isEmpty());
        final Viewport smaller = new Viewport(40, 40, 1, 1, 0, 0, 1, 1);
        capture.execute(DrawingCaptureInputData.event(Kind.SUBMIT, smaller, 0, 0, ++clock));
        assertEquals(Result.INTERRUPTED_ON_RELEASE, results.last.result());
        assertTrue(submissions.isEmpty());
        send(Kind.ARM, 0, 0);
        assertEquals(Result.ARMED, results.last.result());
    }

    @Test
    void queueRefusalAndCorrelatedFailureGoThroughFailureBoundary() {
        final DrawingCaptureInteractor refusing =
                new DrawingCaptureInteractor(results, drawing -> false);
        refusing.execute(DrawingCaptureInputData.event(Kind.ARM, SURFACE, 0, 0, 1));
        refusing.execute(DrawingCaptureInputData.event(Kind.PRESS, SURFACE, 5, 5, 2));
        refusing.execute(DrawingCaptureInputData.event(Kind.SUBMIT, SURFACE, 0, 0, 3));
        assertEquals(Result.UNAVAILABLE, results.last.result());
        assertTrue(results.failure);

        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 4, 4);
        send(Kind.SUBMIT, 0, 0);
        capture.execute(DrawingCaptureInputData.deliveryFailed(submissions.get(0).id()));
        assertEquals(Result.DELIVERY_FAILED, results.last.result());
        assertTrue(results.failure);

        send(Kind.ARM, 0, 0);
        send(Kind.PRESS, 5, 5);
        send(Kind.SUBMIT, 0, 0);
        send(Kind.ARM, 0, 0);
        capture.execute(DrawingCaptureInputData.deliveryFailed(submissions.get(1).id()));
        assertEquals(Result.ARMED, results.last.result());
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
