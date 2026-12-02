package use_case.prepare_spell;

import java.util.Optional;
import java.util.Set;

/** Completes Prepare a Spell after capture on the drawing delivery worker. */
public final class RecognitionInteractor implements CapturedDrawing.Consumer {
    private final Model model;
    private final Set<String> available;
    private final Output output;

    /** Reads a recognition decision for the immutable original gesture. */
    @FunctionalInterface
    public interface Model {
        /**
         * Classifies a gesture using the frozen recognition policy.
         *
         * @param drawing original capture
         * @return accepted stable ID or empty for redraw
         * @throws IllegalStateException if inference is unavailable
         */
        Optional<String> predict(DrawingSubmission drawing);
    }

    /** Receives a single outcome on the recognition worker. */
    @FunctionalInterface
    public interface Output {
        /**
         * Delivers the decision with its original identity and world aim.
         *
         * @param drawing immutable submission
         * @param outcome routing decision
         * @param spell stable identifier for cast and unavailable results, otherwise empty
         */
        void finish(DrawingSubmission drawing, Outcome outcome, String spell);
    }

    /** Describes the observable outcomes of recognising one submitted drawing. */
    public enum Outcome {
        CAST, REDRAW, UNAVAILABLE, FAILED
    }

    /**
     * Connects the local classifier to the game's registered spell IDs.
     *
     * @param model classifier access port
     * @param available registered castable IDs
     * @param output recipient for the completed decision
     */
    public RecognitionInteractor(Model model, Set<String> available, Output output) {
        this.model = model;
        this.available = Set.copyOf(available);
        this.output = output;
    }

    @Override
    public void accept(CapturedDrawing capture) {
        final DrawingSubmission drawing = capture.submission();
        if (!drawing.hasMinimumTrace()) {
            output.finish(drawing, Outcome.REDRAW, "");
            return;
        }
        final Optional<String> prediction;
        try {
            prediction = model.predict(drawing);
        } catch (IllegalStateException failure) {
            output.finish(drawing, Outcome.FAILED, "");
            return;
        }
        if (prediction.isEmpty()) {
            output.finish(drawing, Outcome.REDRAW, "");
        } else if (available.contains(prediction.get())) {
            output.finish(drawing, Outcome.CAST, prediction.get());
        } else {
            output.finish(drawing, Outcome.UNAVAILABLE, prediction.get());
        }
    }
}
