package use_case.prepare_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingSubmission.Bounds;
import use_case.prepare_spell.DrawingSubmission.Point;
import use_case.prepare_spell.DrawingSubmission.Stroke;
import use_case.prepare_spell.DrawingSubmission.Viewport;
import use_case.prepare_spell.RecognitionInteractor.Model;
import use_case.prepare_spell.RecognitionInteractor.Outcome;

/** Checks all routes without requiring a native runtime or Swing. */
class RecognitionInteractorTest {
    @Test
    void registeredUnavailableRedrawAndFailureProduceExactlyOneResult() {
        final CapturedDrawing drawing = capture(12);
        expect(drawing, original -> Optional.of("fireball"), Outcome.CAST, "fireball");
        expect(drawing, original -> Optional.of("whirlwind"), Outcome.UNAVAILABLE, "whirlwind");
        expect(drawing, original -> Optional.empty(), Outcome.REDRAW, "");
        expect(drawing, original -> {
            throw new IllegalStateException("Model unavailable");
        }, Outcome.FAILED, "");
    }

    @Test
    void tinyGestureRejectsBeforeScaling() {
        expect(capture(2), ignored -> {
            throw new AssertionError("Tiny input reached model");
        }, Outcome.REDRAW, "");
    }

    @Test
    void acceptsExactlyTheMinimumSpanAndRejectsJustBelowIt() {
        expect(capture(6), ignored -> Optional.of("fireball"), Outcome.CAST, "fireball");
        expect(capture(5), ignored -> {
            throw new AssertionError("Subminimum input reached model");
        }, Outcome.REDRAW, "");
    }

    @Test
    void distantTapsHaveExtentButNoTracedLength() {
        final List<Stroke> dots = List.of(new Stroke(List.of(new Point(0, 0, 0))),
                new Stroke(List.of(new Point(12, 12, 1))));
        final DrawingSubmission original = new DrawingSubmission(1, 2, dots,
                new Viewport(24, 24, 1, 1, 0, 0, 1, 1), new Bounds(0, 0, 12, 12));
        final CapturedDrawing drawing = new CapturedDrawing(original,
                new CapturedDrawing.CleanImage(24, 24, new byte[576]));
        expect(drawing, ignored -> {
            throw new AssertionError("Pen-up travel reached model");
        }, Outcome.REDRAW, "");
    }

    private static void expect(CapturedDrawing capture, Model model, Outcome expected,
                               String label) {
        final AtomicInteger calls = new AtomicInteger();
        new RecognitionInteractor(model, Set.of("fireball"), (drawing, outcome, spell) -> {
            calls.incrementAndGet();
            assertSame(capture.submission(), drawing);
            assertEquals(expected, outcome);
            assertEquals(label, spell);
        }).accept(capture);
        assertEquals(1, calls.get());
    }

    private static CapturedDrawing capture(int end) {
        final Stroke line = new Stroke(List.of(new Point(0, 0, 1), new Point(end, end, 2)));
        final DrawingSubmission submission = new DrawingSubmission(1, 2, List.of(line),
                new Viewport(24, 24, 1, 1, 20, 40, 1, 1), new Bounds(0, 0, end, end));
        return new CapturedDrawing(submission,
                new CapturedDrawing.CleanImage(24, 24, new byte[576]));
    }
}
