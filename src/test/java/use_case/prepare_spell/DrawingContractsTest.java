package use_case.prepare_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingSubmission.Bounds;
import use_case.prepare_spell.DrawingSubmission.Point;
import use_case.prepare_spell.DrawingSubmission.Stroke;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Checks the drawing behavior at this layer. */
class DrawingContractsTest {
    @Test
    void snapshotOwnsOuterAndInnerLists() {
        final List<Point> points = new ArrayList<>(List.of(new Point(4, 5, 20)));
        final List<Stroke> strokes = new ArrayList<>(List.of(new Stroke(points)));
        final DrawingSubmission drawing = new DrawingSubmission(1, 2, strokes,
                new Viewport(20, 20, 2, 2, 0, 0, 1, 1), new Bounds(4, 5, 4, 5));
        points.clear();
        strokes.clear();
        assertEquals(20, drawing.strokes().get(0).points().get(0).timeMillis());
        assertThrows(UnsupportedOperationException.class, () -> drawing.strokes().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> drawing.strokes().get(0).points().clear());
    }
}
