package use_case.cast_spell;

/**
 * Receives one success or failure result for each casting request.
 */
public interface CastSpellOutputBoundary {

    /**
     * Presents success after one cast has performed its registered effect.
     *
     * @param outputData the accepted spell's identity and new immediate events
     */
    void prepareSuccessView(CastSpellOutputData outputData);

    /**
     * Presents an expected rejection with no gameplay mutation or new effect events.
     *
     * @param errorMessage the reason casting failed
     */
    void prepareFailView(String errorMessage);
}
