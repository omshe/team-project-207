package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.CrystalBurstSpell;
import entity.DirtTileType;
import entity.FireballSpell;
import entity.MeteorShowerSettings;
import entity.MeteorShowerSpell;
import entity.TileMap;
import entity.TileType;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.sound.SoundCue;
import interface_adapter.sound.SoundEvent;
import interface_adapter.sound.SoundViewModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Wires a run as the game does and checks that its sound presenters announce what happens in
 * it on the application's sound view model.
 */
class RunSoundWiringTest {
    private static final int WORLD_SIZE = 1000;
    private static final double MAP_CENTRE = WORLD_SIZE / 2.0;
    // Long enough for a whole meteor shower to land: 6 seconds at 60 ticks a second.
    private static final int SHOWER_TICKS = 361;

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
}
