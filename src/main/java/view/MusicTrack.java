package view;

/** A piece of background music that loops until it is stopped. */
public interface MusicTrack {
    /**
     * Plays the track from its start and keeps looping it until {@link #stop()}, returning at
     * once. Calling it while the track plays starts it over. Safe to call from any thread.
     */
    void loop();

    /**
     * Stops the track. After this the track is silent until {@link #loop()} is called again;
     * stopping a track that is not playing leaves it silent.
     */
    void stop();

    /**
     * Sets how loud the track plays, taking effect at once, also while it plays.
     *
     * @param volume from 0 (silent) to 1 (the track's full volume); values outside that range
     *               are clamped to it
     */
    void setVolume(double volume);
}
