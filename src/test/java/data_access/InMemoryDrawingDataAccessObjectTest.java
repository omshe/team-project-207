package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.DrawingCaptureInputData;
import use_case.prepare_spell.DrawingCaptureInputData.Kind;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingCaptureOutputBoundary;
import use_case.prepare_spell.DrawingCaptureOutputData;
import use_case.prepare_spell.DrawingCaptureOutputData.Result;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Checks the drawing behavior at this layer. */
class InMemoryDrawingDataAccessObjectTest {
    @Test
    void fourEntriesAreAdmittedInOrderAndTheFifthIsRefused() throws InterruptedException {
        final InMemoryDrawingDataAccessObject queue = new InMemoryDrawingDataAccessObject();
        final List<Result> results = new ArrayList<>();
        final DrawingCaptureInteractor capture = new DrawingCaptureInteractor(
                new DrawingCaptureOutputBoundary() {
                    @Override
                    public void present(DrawingCaptureOutputData output) {
                        results.add(output.result());
                    }

                    @Override
                    public void presentFailure(DrawingCaptureOutputData output) {
                        results.add(output.result());
                    }
                }, queue);
        for (int index = 0; index < 5; index++) {
            submit(capture);
        }
        assertEquals(Result.UNAVAILABLE, results.get(results.size() - 1));
        assertEquals(1, queue.take().id());
        assertEquals(2, queue.take().id());
        assertEquals(3, queue.take().id());
        assertEquals(4, queue.take().id());

        submit(capture);
        queue.close();
        assertNull(queue.take());
        submit(capture);
        assertEquals(Result.UNAVAILABLE, results.get(results.size() - 1));
    }

    private static void submit(DrawingCaptureInteractor interactor) {
        final Viewport surface = new Viewport(20, 20, 1, 1, 0, 0, 1, 1);
        interactor.execute(DrawingCaptureInputData.event(Kind.PRESS, surface, 2, 2, 1));
        interactor.execute(DrawingCaptureInputData.event(Kind.RELEASE, surface, 8, 2, 1));
    }
}
