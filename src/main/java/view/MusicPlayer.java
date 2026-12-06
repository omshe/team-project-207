package view;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.Map;
import java.util.Objects;

/**
 * Plays the music that fits the active screen.
 *
 * <ul>
 *   <li>A screen with a track of its own (the main menu, the arena, the death screen) loops
 *       that track at full volume.</li>
 *   <li>A screen without one, such as the pause menu over the arena, keeps the current track
 *       playing at {@link #BACKGROUND_VOLUME}.</li>
 * </ul>
 *
 * <p>Moving to the track that is already playing only changes its volume, so pausing and
 * resuming keep the music's place. Safe to use from any thread.
 */
public final class MusicPlayer {
    /** How loud the current track plays behind a screen that has no track of its own. */
    public static final double BACKGROUND_VOLUME = 0.35;
    private static final double FULL_VOLUME = 1.0;

    private final ScreenViewModel screens;
    private final Map<Screen, MusicTrack> screenTracks;
    private MusicTrack playing;

    /**
     * Creates the player and starts following the screens. Nothing plays until
     * {@link #playForActiveScreen()} or the next screen change.
     *
     * @param screens      the active screen to follow; must not be null
     * @param screenTracks the track each screen plays; the map is copied
     */
    public MusicPlayer(ScreenViewModel screens, Map<Screen, MusicTrack> screenTracks) {
        this.screens = Objects.requireNonNull(screens);
        this.screenTracks = Map.copyOf(screenTracks);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> playForActiveScreen());
    }

    /** Plays the music for the screen that is active now. Call it once the window opens. */
    public synchronized void playForActiveScreen() {
        MusicTrack wanted = screenTracks.get(screens.getActiveScreen());
        double volume = FULL_VOLUME;
        if (wanted == null) {
            wanted = playing;
            volume = BACKGROUND_VOLUME;
        }
        if (wanted == null) {
            return;
        }
        wanted.setVolume(volume);
        if (wanted != playing) {
            if (playing != null) {
                playing.stop();
            }
            playing = wanted;
            playing.loop();
        }
    }
}
