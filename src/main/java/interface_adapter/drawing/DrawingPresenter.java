package interface_adapter.drawing;

import interface_adapter.drawing.DrawingViewModel.Path;
import interface_adapter.drawing.DrawingViewModel.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;
import use_case.prepare_spell.DrawingCaptureOutputBoundary;
import use_case.prepare_spell.DrawingCaptureOutputData;
import use_case.prepare_spell.DrawingSubmission.Stroke;

/** Formats capture output and timestamps its display feedback. */
public final class DrawingPresenter implements DrawingCaptureOutputBoundary {
    private final DrawingViewModel model;
    private final LongSupplier clock;
    private long sessionId;
    private long visibleId;
    private boolean closed;

    /**
     * Connects capture presentation to view storage.
     *
     * @param model destination of display updates
     * @param clock monotonic time source in nanoseconds
     * @throws NullPointerException if a collaborator is null
     */
    public DrawingPresenter(DrawingViewModel model, LongSupplier clock) {
        this.model = Objects.requireNonNull(model);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void present(DrawingCaptureOutputData output) {
        visibleId = output.submissionId();
        final long now = clock.getAsLong();
        switch (output.result()) {
            case ARMED:
            case PREVIEW:
                model.setState(new State(paths(output.strokes()), List.of(), "", 0, 0,
                        output.penDown()));
                break;
            case SUBMITTED:
                sessionId = output.sessionId();
                model.setState(new State(List.of(), paths(output.strokes()),
                        "Drawing submitted", now, now, false));
                break;
            default:
                model.setState(new State(List.of(), List.of(), "", 0, 0, false));
                break;
        }
    }

    @Override
    public void presentFailure(DrawingCaptureOutputData output) {
        visibleId = 0;
        final String message;
        switch (output.result()) {
            case CANCELLED:
                message = "Drawing cancelled. Release Left Shift.";
                break;
            case INTERRUPTED:
                message = "Drawing interrupted. Release Left Shift.";
                break;
            case INTERRUPTED_ON_RELEASE:
                message = "Drawing interrupted. Try again.";
                break;
            case INVALID:
                message = "Drawing unavailable. Release Left Shift.";
                break;
            case POINT_LIMIT:
                message = "Drawing too long. Release Left Shift.";
                break;
            case UNAVAILABLE:
                message = "Drawing queue unavailable. Try again.";
                break;
            default:
                message = "Drawing delivery failed. Try again.";
                break;
        }
        model.setState(new State(List.of(), List.of(), message, 0, clock.getAsLong(), false));
    }

    /** Invalidates results still in flight when this game window closes. */
    public void closeSession() {
        closed = true;
    }

    boolean ownsSession(long id) {
        return !closed && sessionId == id;
    }

    void recognitionFeedback(long id, String message) {
        if (id == visibleId) {
            final State state = model.state();
            model.setState(new State(state.live(), state.fading(), message, state.fadeStarted(),
                    clock.getAsLong(), state.penDown()));
        }
    }

    private static List<Path> paths(List<Stroke> strokes) {
        final List<Path> paths = new ArrayList<>(strokes.size());
        for (Stroke stroke : strokes) {
            paths.add(new Path(stroke));
        }
        return paths;
    }
}
