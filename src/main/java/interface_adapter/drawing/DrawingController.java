package interface_adapter.drawing;

import java.util.Objects;
import use_case.prepare_spell.DrawingCaptureInputBoundary;
import use_case.prepare_spell.DrawingCaptureInputData;
import use_case.prepare_spell.DrawingCaptureInputData.Kind;
import use_case.prepare_spell.DrawingSubmission.Viewport;

/** Translates drawing events into immutable input-boundary data. */
public final class DrawingController {
    /** Names the semantic events exposed to the input driver. */
    public enum Event {
        ARM(Kind.ARM), SUBMIT(Kind.SUBMIT), PRESS(Kind.PRESS), DRAG(Kind.DRAG),
        RELEASE(Kind.RELEASE), LEAVE(Kind.LEAVE), CANCEL(Kind.CANCEL),
        INTERRUPT(Kind.INTERRUPT), REFRESH(Kind.REFRESH);

        private final Kind kind;

        Event(Kind kind) {
            this.kind = kind;
        }
    }

    /** Holds the displayed viewport's coordinates without exposing a use-case type to Swing. */
    public static final class Surface {
        private final Viewport viewport;

        /**
         * Describes the drawing surface at the time an event is delivered.
         *
         * @param width logical width
         * @param height logical height
         * @param scaleX horizontal device scale
         * @param scaleY vertical device scale
         * @param worldX world x at the drawing area's top-left corner
         * @param worldY world y at the drawing area's top-left corner
         * @param worldPerX horizontal world units per logical pixel
         * @param worldPerY vertical world units per logical pixel
         */
        public Surface(int width, int height, double scaleX, double scaleY,
                       double worldX, double worldY, double worldPerX, double worldPerY) {
            viewport = new Viewport(width, height, scaleX, scaleY,
                    worldX, worldY, worldPerX, worldPerY);
        }
    }

    private final DrawingCaptureInputBoundary input;

    /**
     * Connects input translation to the capture policy.
     *
     * @param input capture boundary
     * @throws NullPointerException if input is null
     */
    public DrawingController(DrawingCaptureInputBoundary input) {
        this.input = Objects.requireNonNull(input);
    }

    /**
     * Forwards a semantic event on the capture thread.
     *
     * @param event event role
     * @param surface current viewport, when applicable
     * @param x pointer x in logical pixels, when applicable
     * @param y pointer y in logical pixels, when applicable
     * @param timeMillis event clock time for keyboard or pointer input
     */
    public void dispatch(Event event, Surface surface, double x, double y, long timeMillis) {
        final Viewport viewport = unwrap(surface);
        input.execute(DrawingCaptureInputData.event(event.kind, viewport, x, y, timeMillis));
    }

    /**
     * Reports an unsuccessful background delivery on the capture thread.
     *
     * @param submissionId correlation ID in this controller's session
     */
    public void deliveryFailed(long submissionId) {
        input.execute(DrawingCaptureInputData.deliveryFailed(submissionId));
    }

    private static Viewport unwrap(Surface surface) {
        if (surface == null) {
            return null;
        }
        return surface.viewport;
    }
}
