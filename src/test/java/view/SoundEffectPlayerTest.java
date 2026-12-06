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

/** Checks which sound plays for each cue and screen, including the fallback to the event. */
class SoundEffectPlayerTest {
    private final List<String> played = new ArrayList<>();
    private final SoundViewModel sounds = new SoundViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);

    SoundEffectPlayerTest() {
        new SoundEffectPlayer(sounds, screens, Map.of(
                SoundCue.of(SoundEvent.ENEMY_DEFEATED, "slime"), sound("slime defeated"),
                SoundCue.of(SoundEvent.ENEMY_DEFEATED), sound("any defeat"),
                SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam"), sound("slam"),
                SoundCue.of(SoundEvent.ENEMY_ATTACK, "armored_orc"), sound("orc attack")),
                Map.of(Screen.PAUSED, sound("pause")));
    }

    private SoundEffect sound(String name) {
        return () -> played.add(name);
    }

    @Test
    void cueWithItsOwnSoundPlaysIt() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_DEFEATED, "slime"));

        assertEquals(List.of("slime defeated"), played);
    }

    @Test
    void subjectWithoutItsOwnSoundFallsBackToTheEvent() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_DEFEATED, "goblin"));

        assertEquals(List.of("any defeat"), played);
    }

    @Test
    void detailWithItsOwnSoundPlaysIt() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_ATTACK, "werebear", "slam"));

        assertEquals(List.of("slam"), played);
    }

    @Test
    void detailWithoutItsOwnSoundFallsBackToTheSubject() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_ATTACK, "armored_orc", "attack"));

        assertEquals(List.of("orc attack"), played);
    }

    @Test
    void detailWithoutSubjectSoundFallsBackToTheEvent() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_DEFEATED, "goblin", "burned"));

        assertEquals(List.of("any defeat"), played);
    }

    @Test
    void cueWithNoSoundAtAllIsSilent() {
        sounds.announce(SoundCue.of(SoundEvent.ENEMY_ATTACK, "slime"));
        sounds.announce(SoundCue.of(SoundEvent.WAVE_STARTED));

        assertEquals(List.of(), played);
    }

    @Test
    void screensWithSoundsPlayThemEachTimeTheyAppear() {
        screens.setActiveScreen(Screen.PAUSED);
        screens.setActiveScreen(Screen.GAME);
        screens.setActiveScreen(Screen.PAUSED);

        assertEquals(List.of("pause", "pause"), played);
    }
}
