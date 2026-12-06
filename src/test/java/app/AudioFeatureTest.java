package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CrystalBurstSpell;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.junit.jupiter.api.Test;

/**
 * Checks the sound sheet: every file is a WAV Java can play without extra libraries, and every
 * spell, projectile and mob in the game has a sound of its own.
 */
class AudioFeatureTest {
    // A wizard standing on the test terrain, to build the game's real cast registry.
    private static final double PLAYER_START = 20;
    private static final int PLAYER_SIZE = 10;
    private static final double PLAYER_SPEED = 4;

    private final Map<SoundCue, String> files = AudioFeature.soundEffectFiles();

    @Test
    void everySoundFileIsPcmWav() throws IOException, UnsupportedAudioFileException {
        List<String> paths = new ArrayList<>(files.values());
        paths.addAll(AudioFeature.screenSoundFiles().values());
        paths.addAll(AudioFeature.screenMusicFiles().values());
        for (String path : paths) {
            URL resource = AudioFeature.class.getResource(path);
            assertNotNull(resource, "missing " + path);
            AudioFileFormat format = AudioSystem.getAudioFileFormat(resource);
            assertEquals(AudioFileFormat.Type.WAVE, format.getType(), path);
            assertEquals(AudioFormat.Encoding.PCM_SIGNED, format.getFormat().getEncoding(), path);
        }
    }

    @Test
    void loadsAndConnectsEverySoundWithoutError() {
        // Without audio output the clips load as empty and the game simply runs silently.
        AudioFeature.load().connect(new ScreenViewModel(Screen.MAIN_MENU), new SoundViewModel());
    }

    @Test
    void deathScreenPlaysTheDeathTheme() {
        assertEquals(AudioFeature.DEATH_THEME,
                AudioFeature.screenMusicFiles().get(Screen.GAME_OVER));
    }

    @Test
    void tutorialKeepsTheMenuTheme() {
        assertEquals(AudioFeature.MENU_THEME,
                AudioFeature.screenMusicFiles().get(Screen.MAIN_MENU));
        assertEquals(AudioFeature.MENU_THEME,
                AudioFeature.screenMusicFiles().get(Screen.TUTORIAL));
    }

    @Test
    void silentSoundsHaveNoMusic() {
        assertTrue(AudioFeature.silent()
                .connect(new ScreenViewModel(Screen.MAIN_MENU), new SoundViewModel()).isEmpty());
    }

    @Test
    void everySpellHasItsOwnCastSound() {
        // Every spell the game can cast, so a newly registered spell fails here until it has one.
        Player player = new Player(PLAYER_START, PLAYER_START, PLAYER_SIZE, PLAYER_SPEED);
        Set<String> spellIds = Main.createCastConfiguration(player, new EnemyWave(),
                ChainLightningWiringTest.terrain(), new CastSpellViewModel(),
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()))
                .getAvailableSpellIds();
        for (String spellId : spellIds) {
            assertTrue(files.containsKey(SoundCue.of(SoundEvent.SPELL_CAST, spellId)), spellId);
        }
    }

    @Test
    void everyProjectileHasItsOwnImpactSound() {
        Set<String> projectileTypes = Main.createProjectileConfiguration(new FireballSpell(),
                new CrystalBurstSpell()).getImpactBehaviors().keySet();
        for (String typeId : projectileTypes) {
            assertTrue(files.containsKey(SoundCue.of(SoundEvent.PROJECTILE_IMPACT, typeId)),
                    typeId);
        }
    }

    @Test
    void everyMobHasItsOwnDefeatSound() {
        for (String typeId : Main.createMobSprites().keySet()) {
            assertTrue(files.containsKey(SoundCue.of(SoundEvent.ENEMY_DEFEATED, typeId)),
                    typeId);
        }
    }

    @Test
    void everyTimedAttackHasSound() {
        for (SoundCue attack : AudioFeature.attackSoundTicks().keySet()) {
            assertTrue(files.containsKey(attack) || files.containsKey(attack.withoutDetail()),
                    attack.toString());
        }
    }

    @Test
    void everyWerebearMoveHasItsOwnTimedSound() {
        for (String move : List.of(Main.WEREBEAR_SWIPE, Main.WEREBEAR_COMBO, Main.WEREBEAR_SLAM,
                Main.WEREBEAR_LEAP, Main.WEREBEAR_ROAR)) {
            SoundCue attack = SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.WEREBEAR, move);
            assertTrue(files.containsKey(attack), move);
            assertTrue(AudioFeature.attackSoundTicks().containsKey(attack), move);
        }
    }

    @Test
    void comboSoundsOnBothClawsAndLeapOnLanding() {
        Map<SoundCue, Set<Integer>> ticks = AudioFeature.attackSoundTicks();

        assertEquals(Set.of(Main.COMBO_FIRST_STRIKE_TICKS, Main.COMBO_SECOND_STRIKE_TICKS),
                ticks.get(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.WEREBEAR,
                        Main.WEREBEAR_COMBO)));
        assertEquals(Set.of(Main.LEAP_CROUCH_TICKS + Main.LEAP_FLIGHT_TICKS),
                ticks.get(SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.WEREBEAR,
                        Main.WEREBEAR_LEAP)));
    }

    @Test
    void everyMomentExceptMobAttacksHasFallbackSound() {
        for (SoundEvent event : SoundEvent.values()) {
            boolean hasFallback = files.containsKey(SoundCue.of(event));
            assertEquals(event != SoundEvent.ENEMY_ATTACK, hasFallback, event.toString());
        }
    }
}
