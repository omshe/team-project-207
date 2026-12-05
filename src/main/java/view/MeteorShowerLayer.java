package view;

import interface_adapter.cast_spell.CastSpellState;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.MeteorImpactDisplayData;
import interface_adapter.cast_spell.MeteorShowerDisplayData;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/** Owns meteor-only cosmetic playback on Swing's thread, with no entity access. */
public final class MeteorShowerLayer {
    private static final int[] FRAME_TICKS = {7, 7, 8, 7};
    private static final int[] FRAME_START = {0, 7, 14, 22};
    private static final double IMPACT_TICKS = 28.8;
    private static final double FADE_TICKS = 8.4;
    private final CastSpellViewModel viewModel;
    private final MeteorShowerSprite sprite;
    private final List<Playback> active = new ArrayList<>();

    /**
     * Connects one rendering consumer to the existing shared presentation store.
     *
     * @param viewModel casting display state and meteor-only event queue
     * @param sprite approved loaded meteor artwork
     * @throws NullPointerException if a dependency is null
     */
    public MeteorShowerLayer(CastSpellViewModel viewModel, MeteorShowerSprite sprite) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.sprite = Objects.requireNonNull(sprite);
    }

    /**
     * Draws current descents and consumes only meteor impacts for retained playback.
     * Every event starts at pose zero, even after delayed consumption. At most one pose
     * advances per paint; slow paints may lengthen cosmetics but cannot change damage.
     *
     * @param graphics already camera-translated world surface, left unchanged
     */
    public void paintWorld(Graphics2D graphics) {
        List<MeteorImpactDisplayData> incoming = viewModel.drainMeteorImpacts();
        CastSpellState state = viewModel.getState();
        long tick = state.getMeteorAnimationTick();
        for (MeteorImpactDisplayData event : incoming) {
            active.add(new Playback(event, tick));
        }
        for (MeteorShowerDisplayData shower : state.getMeteorShowers()) {
            sprite.drawShower(graphics, shower);
        }
        Iterator<Playback> iterator = active.iterator();
        while (iterator.hasNext()) {
            Playback playback = iterator.next();
            if (tick - playback.frameStartedTick >= FRAME_TICKS[playback.frame]) {
                playback.frame++;
                playback.frameStartedTick = tick;
            }
            if (playback.frame >= sprite.getImpactFrameCount()) {
                iterator.remove();
            } else {
                long localAge = Math.max(0, tick - playback.frameStartedTick);
                double age = FRAME_START[playback.frame]
                        + Math.min(FRAME_TICKS[playback.frame] - 1, localAge);
                double opacity = Math.min(1, Math.max(0, (IMPACT_TICKS - age) / FADE_TICKS));
                sprite.drawImpact(graphics, playback.event, playback.frame, opacity);
            }
        }
    }

    private static final class Playback {
        private final MeteorImpactDisplayData event;
        private long frameStartedTick;
        private int frame;

        private Playback(MeteorImpactDisplayData event, long tick) {
            this.event = event;
            frameStartedTick = tick;
        }
    }
}
