package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.CrystalBurstSpell;
import entity.DirtTileType;
import entity.Enemy;
import entity.FireballSpell;
import entity.MeteorShowerSettings;
import entity.MeteorShowerSpell;
import entity.RunProgress;
import entity.TileMap;
import entity.TileType;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.KeyboardInput;
import view.ShieldKey;

/**
 * Wires a run as the game does and checks that its sound presenters announce what happens in
 * it on the application's sound view model.
 */
class RunSoundWiringTest {
    private static final int WORLD_SIZE = 1000;
    private static final double MAP_CENTRE = WORLD_SIZE / 2.0;
    // Long enough for a whole meteor shower to land: 6 seconds at 60 ticks a second.
    private static final int SHOWER_TICKS = 361;
    // The werebear's first wave, and long enough for it to finish any move and then roar.
    private static final int BOSS_WAVE = 5;
    private static final int FULL_HEALTH = 10;
    private static final int ROAR_WAIT_TICKS = 150;
    // As in the game, a defeated mob stays to play its death animation (about a second).
    private static final int DEFEAT_TICKS = 60;

    private final TileMap terrain =
            new TileMap(new TileType[][] {{new DirtTileType()}}, WORLD_SIZE);
    private final SoundViewModel sounds = new SoundViewModel();
    private final List<SoundCue> cues = new ArrayList<>();
    private final RunConfiguration run = new RunConfiguration("run", 0,
            Main.createSession("field", terrain), terrain,
            Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()), 0,
            new Random(1), Main.createWaveRoster(new Random(1)), () -> 0, null, sounds);

    RunSoundWiringTest() {
        sounds.addPropertyChangeListener(event -> cues.add((SoundCue) event.getNewValue()));
    }

    @Test
    void meteorShowerSoundsItsCastAndEveryLanding() {
        String meteor = new MeteorShowerSpell().getId();
        CastSpellController casts = run.getCasting().getController();

        casts.queueCast(meteor, MAP_CENTRE, MAP_CENTRE);
        for (int tick = 0; tick < SHOWER_TICKS; tick++) {
            casts.tick();
        }

        assertEquals(SoundCue.of(SoundEvent.SPELL_CAST, meteor), cues.get(0));
        // Every meteor of the shower lands on a tick of its own.
        assertEquals(MeteorShowerSettings.referenceLandings().size(),
                Collections.frequency(cues, SoundCue.of(SoundEvent.METEOR_IMPACT)));
    }

    @Test
    void werebearRoarsOnceAsItEnragesAndSoundsItsDefeat() {
        RunConfiguration bossRun = new RunConfiguration("boss", 0,
                Main.createRestoredSession("field", terrain,
                        new RunProgress("boss", BOSS_WAVE, FULL_HEALTH, 0)),
                terrain, Main.createProjectileConfiguration(new FireballSpell(),
                        new CrystalBurstSpell()), DEFEAT_TICKS, new Random(1),
                Main.createWaveRoster(new Random(1)), () -> 0, null, sounds);
        GameLoop loop = bossRun.createLoop(new KeyboardInput(), new ShieldKey(), new JPanel());
        loop.resume();
        loop.tick();
        Enemy werebear = bossRun.getSession().getEnemyWave().getActiveEnemies().stream()
                .filter(enemy -> Main.WEREBEAR.equals(enemy.getTypeId()))
                .findFirst().orElseThrow();

        // Below half health it enrages and roars as soon as its current move is over.
        werebear.takeDamage(werebear.getMaxHealth() - werebear.getMaxHealth() / 4);
        for (int tick = 0; tick < ROAR_WAIT_TICKS; tick++) {
            loop.tick();
        }
        werebear.defeat();
        loop.tick();
        loop.tick();

        assertEquals(1, Collections.frequency(cues,
                SoundCue.of(SoundEvent.ENEMY_ATTACK, Main.WEREBEAR, Main.WEREBEAR_ROAR)));
        assertEquals(1, Collections.frequency(cues,
                SoundCue.of(SoundEvent.ENEMY_DEFEATED, Main.WEREBEAR)));
    }

    @Test
    void holdingSpaceSoundsTheShieldGoingUpOnce() throws Exception {
        JPanel surface = new JPanel();
        ShieldKey space = new ShieldKey();
        GameLoop loop = run.createLoop(new KeyboardInput(), space, surface);
        loop.resume();
        SwingUtilities.invokeAndWait(() -> space.keyPressed(
                new KeyEvent(surface, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_SPACE, ' ')));

        loop.tick();
        loop.tick();

        assertEquals(1, Collections.frequency(cues, SoundCue.of(SoundEvent.SHIELD_RAISED)));
    }
}
