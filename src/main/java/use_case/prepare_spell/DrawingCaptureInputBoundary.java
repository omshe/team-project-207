package use_case.prepare_spell;

/** Accepts one semantic drawing event on the owning input thread. */
public interface DrawingCaptureInputBoundary {
    /**
     * Updates drawing capture and reports results via its output boundary.
     *
     * @param input semantic event
     */
    void execute(DrawingCaptureInputData input);
}
