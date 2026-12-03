package view;

import interface_adapter.cast_spell.SpellPathDisplayData;
import java.awt.Graphics2D;

/** Cosmetic playback for immutable world paths; implementations cannot apply gameplay hits. */
public interface SpellPathRenderer {
    /**
     * Returns the number of visual poses, independent of game rules.
     *
     * @return a positive frame count
     */
    int getFrameCount();

    /**
     * Draws the entire captured path without changing the caller's graphics state.
     *
     * @param graphics world-space drawing surface
     * @param path immutable captured points, without entity references
     * @param frame zero-based pose satisfying {@code 0 <= frame < getFrameCount()}
     * @throws IllegalArgumentException if frame is negative or is at least
     *     {@link #getFrameCount()}
     */
    void draw(Graphics2D graphics, SpellPathDisplayData path, int frame);
}
