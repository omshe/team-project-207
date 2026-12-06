package interface_adapter.drawing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import use_case.prepare_spell.DrawingSubmission.Stroke;

/** Holds drawing display state on the input and paint thread. */
public final class DrawingViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private State state = new State(List.of(), List.of(), "", 0, 0, false);

    /** Creates an empty ink display. */
    public DrawingViewModel() {
    }

    /**
     * Returns latest immutable state.
     *
     * @return latest immutable state
     */
    public State state() {
        return state;
    }

    /**
     * Notifies a subscriber when the presenter publishes a new display state.
     *
     * @param listener recipient of state change notifications
     */
    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /**
     * Removes a previous subscriber.
     *
     * @param listener subscriber to remove
     */
    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    void setState(State next) {
        final State previous = state;
        state = next;
        changes.firePropertyChange("drawing", previous, next);
    }

    /**
     * Represents immutable live ink, frozen ink and feedback in a single view update. Feedback
     * is either a plain message or a fizzle: the frozen ink did not become a spell, and the
     * message says why.
     */
    public static final class State {
        private final boolean penDown;
        private final List<Path> live;
        private final List<Path> fading;
        private final String message;
        private final long fadeStarted;
        private final long messageStarted;
        private final boolean fizzled;

        State(List<Path> live, List<Path> fading, String message,
              long fadeStarted, long messageStarted, boolean penDown) {
            this(live, fading, message, fadeStarted, messageStarted, penDown, false);
        }

        State(List<Path> live, List<Path> fading, String message,
              long fadeStarted, long messageStarted, boolean penDown, boolean fizzled) {
            this.fizzled = fizzled;
            this.penDown = penDown;
            this.live = List.copyOf(live);
            this.fading = List.copyOf(fading);
            this.message = message;
            this.fadeStarted = fadeStarted;
            this.messageStarted = messageStarted;
        }

        /**
         * Returns whether the wand tip is currently touching the surface.
         *
         * @return whether the wand tip is currently touching the surface
         */
        public boolean penDown() {
            return penDown;
        }

        /**
         * Returns paths still being drawn, in stroke order.
         *
         * @return paths still being drawn, in stroke order
         */
        public List<Path> live() {
            return live;
        }

        /**
         * Returns frozen paths for the presentation-only submit fade.
         *
         * @return frozen paths for the presentation-only submit fade
         */
        public List<Path> fading() {
            return fading;
        }

        /**
         * Returns the current player-facing feedback.
         *
         * @return the current player-facing feedback
         */
        public String message() {
            return message;
        }

        /**
         * Returns monotonic clock time of the submit fade, in nanoseconds.
         *
         * @return monotonic clock time of the submit fade, in nanoseconds
         */
        public long fadeStarted() {
            return fadeStarted;
        }

        /**
         * Returns monotonic clock time of the current feedback, in nanoseconds.
         *
         * @return monotonic clock time of the current feedback, in nanoseconds
         */
        public long messageStarted() {
            return messageStarted;
        }

        /**
         * Returns whether the feedback is a fizzle: the frozen ink in {@link #fading()} did not
         * become a spell, so the view breaks it up instead of fading it, and {@link #message()}
         * says why.
         *
         * @return {@code true} for a fizzle; {@code false} for a plain message or none
         */
        public boolean fizzled() {
            return fizzled;
        }
    }

    /** Gives the view a coordinate-only read interface to one immutable stroke. */
    public static final class Path {
        private final Stroke stroke;

        Path(Stroke stroke) {
            this.stroke = stroke;
        }

        /**
         * Returns number of recorded points.
         *
         * @return number of recorded points
         */
        public int size() {
            return stroke.points().size();
        }

        /**
         * Reads an original x coordinate.
         *
         * @param index point index
         * @return surface x in logical pixels
         * @throws IndexOutOfBoundsException for an invalid index
         */
        public double horizontal(int index) {
            return stroke.points().get(index).horizontal();
        }

        /**
         * Reads an original y coordinate.
         *
         * @param index point index
         * @return surface y in logical pixels
         * @throws IndexOutOfBoundsException for an invalid index
         */
        public double vertical(int index) {
            return stroke.points().get(index).vertical();
        }
    }
}
