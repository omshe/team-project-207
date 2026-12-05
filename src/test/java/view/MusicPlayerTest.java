package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks which track plays, and how loud, as screens change and the player falls. */
class MusicPlayerTest {
    private static final double FULL = 1.0;
    private static final double QUIET = MusicPlayer.BACKGROUND_VOLUME;

    private final List<String> log = new ArrayList<>();
    private final SoundViewModel sounds = new SoundViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
    private final MusicPlayer music = new MusicPlayer(screens, sounds,
            Map.of(Screen.MAIN_MENU, track("menu"), Screen.GAME, track("arena")),
            track("death"));

    private MusicTrack track(String name) {
        return new MusicTrack() {
            @Override
            public void loop() {
                log.add(name + " loops");
            }

            @Override
            public void stop() {
                log.add(name + " stops");
            }

            @Override
            public void setVolume(double volume) {
                log.add(name + " at " + volume);
            }
        };
    }

    private List<String> takeLog() {
        List<String> taken = List.copyOf(log);
        log.clear();
        return taken;
    }

    @Test
    void nothingPlaysUntilAsked() {
        assertEquals(List.of(), takeLog());
    }

    @Test
    void menuThemeLoopsOnTheMainMenu() {
        music.playForActiveScreen();

        assertEquals(List.of("menu at " + FULL, "menu loops"), takeLog());
    }

    @Test
    void startingTheRunSwitchesToTheArenaTheme() {
        music.playForActiveScreen();
        takeLog();

        screens.setActiveScreen(Screen.GAME);

        assertEquals(List.of("arena at " + FULL, "menu stops", "arena loops"), takeLog());
    }

    @Test
    void pausingQuietsTheArenaThemeAndResumingKeepsItsPlace() {
        screens.setActiveScreen(Screen.GAME);
        takeLog();

        screens.setActiveScreen(Screen.PAUSED);
        screens.setActiveScreen(Screen.GAME);

        assertEquals(List.of("arena at " + QUIET, "arena at " + FULL), takeLog());
    }

    @Test
    void defeatSwitchesToTheDeathThemeOnEveryScreen() {
        screens.setActiveScreen(Screen.GAME);
        takeLog();

        sounds.announce(SoundCue.of(SoundEvent.PLAYER_DEFEATED));
        screens.setActiveScreen(Screen.PAUSED);
        sounds.announce(SoundCue.of(SoundEvent.PLAYER_DEFEATED));

        assertEquals(List.of("death at " + FULL, "arena stops", "death loops",
                "death at " + FULL), takeLog());
    }

    @Test
    void otherCuesLeaveTheMusicAlone() {
        screens.setActiveScreen(Screen.GAME);
        takeLog();

        sounds.announce(SoundCue.of(SoundEvent.PLAYER_HURT));
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_DEFEATED, "slime"));

        assertEquals(List.of(), takeLog());
    }

    @Test
    void screenWithoutMusicStaysSilentWhenNothingPlays() {
        screens.setActiveScreen(Screen.PAUSED);

        assertEquals(List.of(), takeLog());
    }
}
