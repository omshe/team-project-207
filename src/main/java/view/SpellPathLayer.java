package view;

import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Retains consumed instant paths for cosmetic playback on Swing's rendering thread. */
public final class SpellPathLayer {
    private static final int TICKS_PER_FRAME = 2;
    private final CastSpellViewModel viewModel;
    private final Map<String, SpellPathRenderer> renderers;
    private final List<Playback> active = new ArrayList<>();

    /**
     * Creates a visual registry without live entities or authoritative timers.
     *
     * @param viewModel shared casting presentation store
     * @param renderers spell IDs and cosmetic path renderers
     * @throws NullPointerException if a dependency or registry entry is null
     */
    public SpellPathLayer(CastSpellViewModel viewModel, Map<String, SpellPathRenderer> renderers) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.renderers = Map.copyOf(renderers);
    }

    /**
     * Consumes each event once and paints in world coordinates using the existing tick.
     * All segments appear immediately. Repaints at the same tick never advance playback.
     * At most one pose advances per paint, matching existing projectile impact playback;
     * slow rendering can lengthen the cosmetic fade but cannot change gameplay timing.
     *
     * @param graphics the already camera-translated world drawing surface
     * @throws IllegalStateException if an event has no registered renderer
     */
    public void paintWorld(Graphics2D graphics) {
        List<SpellPathDisplayData> incoming = viewModel.drainPaths();
        long tick = viewModel.getState().getAnimationTick();
        for (SpellPathDisplayData path : incoming) {
            SpellPathRenderer renderer = renderers.get(path.getSpellId());
            if (renderer == null) {
                throw new IllegalStateException(
                        "No path renderer registered for " + path.getSpellId());
            }
            active.add(new Playback(path, renderer, tick));
        }
        Iterator<Playback> iterator = active.iterator();
        while (iterator.hasNext()) {
            Playback playback = iterator.next();
            if (tick - playback.frameStartedTick >= TICKS_PER_FRAME) {
                playback.frame++;
                playback.frameStartedTick = tick;
            }
            if (playback.frame >= playback.renderer.getFrameCount()) {
                iterator.remove();
            } else {
                playback.renderer.draw(graphics, playback.path, playback.frame);
            }
        }
    }

    private static final class Playback {
        private final SpellPathDisplayData path;
        private final SpellPathRenderer renderer;
        private long frameStartedTick;
        private int frame;

        private Playback(SpellPathDisplayData path, SpellPathRenderer renderer, long tick) {
            this.path = path;
            this.renderer = renderer;
            frameStartedTick = tick;
        }
    }
}
