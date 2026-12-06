package use_case.prepare_spell;

/** Receives drawing results on the input thread in event order. */
public interface DrawingCaptureOutputBoundary {
    /**
     * Presents a capture state change.
     *
     * @param output immutable outcome and associated paths
     */
    void present(DrawingCaptureOutputData output);

    /**
     * Presents a failed capture or delivery.
     *
     * @param output immutable failure outcome
     */
    void presentFailure(DrawingCaptureOutputData output);
}
