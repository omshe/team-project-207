package view;

import java.awt.Graphics2D;

/**
 * The part of a tutorial spell card that differs from spell to spell: how the wizard casts the
 * spell, and the spell's targets and animation on the card's stage. A demo loops: every loop
 * starts with the wizard's cast, and the spell leaves the staff on the motion's
 * {@link CastingWizard.Motion#releaseTick() release tick}. A new spell is shown on the tutorial
 * by adding a new implementation, without changing the card.
 */
interface SpellDemo {
    /**
     * Returns how the wizard casts this spell.
     *
     * @return the cast animation the wizard plays at the start of every loop; never null
     */
    CastingWizard.Motion motion();

    /**
     * Draws the spell's targets and the spell itself at one moment of the loop, over the
     * wizard. Implementations draw only on the stage, and may leave the graphics' colour,
     * stroke and rendering hints changed but never its transform, clip or composite.
     *
     * @param graphics where to draw, clipped to the stage
     * @param stage    where the ground and the staff's tip are
     * @param tick     ticks since the loop started, from 0 to {@link SpellCard#LOOP_TICKS} - 1
     */
    void draw(Graphics2D graphics, DemoStage stage, int tick);
}
