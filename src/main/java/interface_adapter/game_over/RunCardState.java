package interface_adapter.game_over;

import java.util.Arrays;

/** What the death screen shows about saving the run card. Immutable. */
public final class RunCardState {
    /** The state before the player has tried to save a card. */
    public static final RunCardState IDLE = new RunCardState(false, "", false, null);

    private final boolean busy;
    private final String message;
    private final boolean error;
    private final byte[] previewPng;

    /**
     * Creates the state. The preview is copied, so later changes to the array do not affect it.
     *
     * @param busy       whether a card is being generated or saved right now
     * @param message    the status line to show; empty for none
     * @param error      whether the status line reports a failure
     * @param previewPng the last saved card, PNG-encoded, or {@code null} if none was saved
     */
    public RunCardState(boolean busy, String message, boolean error, byte[] previewPng) {
        this.busy = busy;
        this.message = message;
        this.error = error;
        if (previewPng == null) {
            this.previewPng = null;
        } else {
            this.previewPng = Arrays.copyOf(previewPng, previewPng.length);
        }
    }

    /**
     * Returns whether a card is being generated or saved, so Save Run Card should be disabled.
     *
     * @return {@code true} while a save is in progress
     */
    public boolean isBusy() {
        return busy;
    }

    /**
     * Returns the status line.
     *
     * @return the message to show; empty for none, never null
     */
    public String getMessage() {
        return message;
    }

    /**
     * Returns whether the status line reports a failure.
     *
     * @return {@code true} if the last attempt failed
     */
    public boolean isError() {
        return error;
    }

    /**
     * Returns the last saved card, for a preview.
     *
     * @return a copy of the PNG bytes, or {@code null} if no card has been saved
     */
    public byte[] getPreviewPng() {
        if (previewPng == null) {
            return null;
        }
        return Arrays.copyOf(previewPng, previewPng.length);
    }
}
