package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.ProjectileImpactDisplayData;
import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks exactly-once consumption and playback against the existing simulation clock. */
class SpellPathLayerTest {
    private final CastSpellViewModel model = new CastSpellViewModel();
    private final List<Integer> frames = new ArrayList<>();
    private final SpellPathRenderer renderer = new SpellPathRenderer() {
        @Override
        public int getFrameCount() {
            return 8;
        }

        @Override
        public void draw(Graphics2D graphics, SpellPathDisplayData path, int frame) {
            frames.add(frame);
        }
    };
    private final SpellPathLayer layer = new SpellPathLayer(model,
            Map.of("chain_lightning", renderer));

    @Test
    void delayedConsumptionStartsAtZeroAndRepeatedPaintDoesNotAdvance() {
        queue();
        tick(100);
        paint();
        paint();
        assertEquals(List.of(0, 0), frames);
        assertTrue(model.drainPaths().isEmpty());
        tick(101);
        paint();
        tick(102);
        paint();
        assertEquals(List.of(0, 0, 0, 1), frames);
    }

    @Test
    void eightPosesExpireAtSixteenTicksWithoutAnyAdditionalEvents() {
        queue();
        for (int tick = 0; tick <= 16; tick += 2) {
            tick(tick);
            paint();
        }
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), frames);
        paint();
        assertEquals(8, frames.size());
    }

    @Test
    void separateCastsSurviveSnapshotsAndNeverConsumeProjectileImpacts() {
        queue();
        queue();
        model.updateProjectiles(0, List.of(), List.of(
                new ProjectileImpactDisplayData("fireball", 50, 50)));
        model.setStatusMessage("Rejected later cast.");
        paint();
        assertEquals(List.of(0, 0), frames);
        assertEquals(1, model.drainImpacts().size());
        tick(1000);
        paint();
        assertEquals(List.of(0, 0, 1, 1), frames);
    }

    @Test
    void missingVisualRegistrationFailsClearly() {
        queue();
        SpellPathLayer incomplete = new SpellPathLayer(model, Map.of());
        Graphics2D graphics = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB)
                .createGraphics();
        assertThrows(IllegalStateException.class, () -> incomplete.paintWorld(graphics));
        graphics.dispose();
    }

    private void queue() {
        model.presentCast("Cast.", List.of(new SpellPathDisplayData("chain_lightning", List.of(
                new SpellPathDisplayData.Point(0, 0), new SpellPathDisplayData.Point(10, 10)))));
    }

    private void tick(long tick) {
        model.updateProjectiles(tick, List.of(), List.of());
    }

    private void paint() {
        Graphics2D graphics = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB)
                .createGraphics();
        layer.paintWorld(graphics);
        graphics.dispose();
    }
}
