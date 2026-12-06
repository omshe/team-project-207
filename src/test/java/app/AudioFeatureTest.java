package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChainLightningSpell;
import entity.CrystalBurstSpell;
import entity.FireballSpell;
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
    void silentSoundsHaveNoMusic() {
        assertTrue(AudioFeature.silent()
                .connect(new ScreenViewModel(Screen.MAIN_MENU), new SoundViewModel()).isEmpty());
    }

    @Test
    void everySpellHasItsOwnCastSound() {
        for (String spellId : List.of(new FireballSpell().getId(), new CrystalBurstSpell().getId(),
                new ChainLightningSpell().getId())) {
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
        for (String typeId : AudioFeature.attackSoundTicks().keySet()) {
            assertTrue(files.containsKey(SoundCue.of(SoundEvent.ENEMY_ATTACK, typeId)), typeId);
        }
    }

    @Test
    void everyMomentExceptMobAttacksHasFallbackSound() {
        for (SoundEvent event : SoundEvent.values()) {
            boolean hasFallback = files.containsKey(SoundCue.of(event));
            assertEquals(event != SoundEvent.ENEMY_ATTACK, hasFallback, event.toString());
        }
    }
}
