package interface_adapter.sound;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;

/**
 * Carries the moments the sound presenters want heard to the view that plays them. Each
 * announced cue is passed to listeners as the new value of a {@link #CUE_PROPERTY} event.
 */
public final class SoundViewModel {
    /** Property fired by {@link #announce(SoundCue)}; its new value is the {@link SoundCue}. */
    public static final String CUE_PROPERTY = "cue";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    /**
     * Announces a moment to be heard. Listeners are notified on the calling thread before this
     * returns, every time, even when the same cue was announced just before.
     *
     * @param cue what should be heard; must not be null
     * @throws NullPointerException if {@code cue} is null
     */
    public void announce(SoundCue cue) {
        support.firePropertyChange(CUE_PROPERTY, null, Objects.requireNonNull(cue));
    }

    /**
     * Registers a listener for announced cues. The event's new value is the {@link SoundCue}.
     *
     * @param listener observer to notify
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(CUE_PROPERTY, listener);
    }

    /**
     * Removes a listener registered with {@link #addPropertyChangeListener}.
     *
     * @param listener observer whose registration should be removed
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(CUE_PROPERTY, listener);
    }
}
