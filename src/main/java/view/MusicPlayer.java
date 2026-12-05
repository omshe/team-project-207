package view;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.util.Map;
import java.util.Objects;

/**
 * Plays the music that fits the active screen, and the death theme once the player falls.
 *
 * <ul>
 *   <li>A screen with a track of its own (the main menu, the arena) loops that track at full
 *       volume.</li>
 *   <li>A screen without one, such as the pause menu over the arena, keeps the current track
 *       playing at {@link #BACKGROUND_VOLUME}.</li>
 *   <li>Once the player's defeat is announced, the death theme loops at full volume on every
 *       screen until the game closes. (A run cannot be restarted after a defeat yet.)</li>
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
    private final MusicTrack deathTrack;
    private MusicTrack playing;
    private boolean playerDefeated;

    /**
     * Creates the player and starts following the screens and the player's defeat. Nothing
     * plays until {@link #playForActiveScreen()} or the next screen change.
     *
     * @param screens      the active screen to follow; must not be null
     * @param sounds       announced cues, watched for the player's defeat; must not be null
     * @param screenTracks the track each screen plays; the map is copied
     * @param deathTrack   the track played once the player is defeated; must not be null
     */
    public MusicPlayer(ScreenViewModel screens, SoundViewModel sounds,
                       Map<Screen, MusicTrack> screenTracks, MusicTrack deathTrack) {
        this.screens = Objects.requireNonNull(screens);
        this.screenTracks = Map.copyOf(screenTracks);
        this.deathTrack = Objects.requireNonNull(deathTrack);
        screens.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> playForActiveScreen());
        sounds.addPropertyChangeListener(event -> hear((SoundCue) event.getNewValue()));
    }

    /** Plays the music for the screen that is active now. Call it once the window opens. */
    public synchronized void playForActiveScreen() {
        MusicTrack wanted = screenTracks.get(screens.getActiveScreen());
        double volume = FULL_VOLUME;
        if (playerDefeated) {
            wanted = deathTrack;
        } else if (wanted == null) {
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

    private synchronized void hear(SoundCue cue) {
        if (cue.getEvent() == SoundEvent.PLAYER_DEFEATED && !playerDefeated) {
            playerDefeated = true;
            playForActiveScreen();
        }
    }
}
