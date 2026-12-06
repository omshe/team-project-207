package interface_adapter.drawing;

import java.util.concurrent.Executor;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor;

/**
 * Routes worker decisions to the active game session on the UI executor. A recognized spell is
 * queued to be cast; any other result makes the drawing fizzle, with a short reason: the rune
 * was not recognized, the spell it matched cannot be cast yet, or recognition failed.
 */
public final class RecognitionPresenter implements RecognitionInteractor.Output {
    /** Queues an accepted cast for processing on the next game tick. */
    @FunctionalInterface
    public interface CastQueue {
        /**
         * Admits one request for the specified world-space target.
         *
         * @param spell stable registered ID
         * @param worldX frozen horizontal aim
         * @param worldY frozen vertical aim
         */
        void enqueue(String spell, double worldX, double worldY);
    }

    private final DrawingPresenter drawing;
    private final Executor eventThread;
    private final CastQueue casts;
    private long lastHandled;

    /**
     * Connects recognition output to the drawing display and existing cast queue.
     *
     * @param drawing presenter belonging to this session
     * @param eventThread ordered UI executor
     * @param casts game-loop cast queue
     */
    public RecognitionPresenter(DrawingPresenter drawing, Executor eventThread, CastQueue casts) {
        this.drawing = drawing;
        this.eventThread = eventThread;
        this.casts = casts;
    }

    @Override
    public void finish(DrawingSubmission submission, RecognitionInteractor.Outcome outcome,
                       String spell) {
        eventThread.execute(() -> handle(submission, outcome, spell));
    }

    private void handle(DrawingSubmission submission, RecognitionInteractor.Outcome outcome,
                        String spell) {
        if (!drawing.ownsSession(submission.sessionId()) || submission.id() <= lastHandled) {
            return;
        }
        lastHandled = submission.id();
        final String message;
        switch (outcome) {
            case CAST:
                casts.enqueue(spell, submission.aim().horizontal(), submission.aim().vertical());
                return;
            case REDRAW:
                message = "Unknown rune";
                break;
            case UNAVAILABLE:
                message = displayName(spell) + " is not learned yet";
                break;
            case FAILED:
            default:
                message = "Recognition failed. Try again";
                break;
        }
        drawing.recognitionFizzled(submission.id(), message);
    }

    private static String displayName(String spell) {
        final StringBuilder name = new StringBuilder();
        for (String word : spell.split("_")) {
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }
}
