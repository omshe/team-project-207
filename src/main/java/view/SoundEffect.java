package view;

/** A short sound, such as a spell being cast, that can be started at any moment. */
public interface SoundEffect {
    /**
     * Plays the sound from its start and returns at once while it plays. Playing it again
     * before it ends restarts it, so one sound never piles up on itself. Safe to call from any
     * thread.
     */
    void play();
}
