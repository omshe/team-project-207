package use_case.cast_spell;

/**
 * Answers whether the arena's terrain leaves a clear straight line between two world points,
 * so a spell that cannot pass walls (lightning) knows which enemies it can reach.
 */
public interface LineOfSightDataAccessInterface {
    /**
     * Reports whether a straight line between two world points crosses only terrain that
     * mobs and the player can stand on. Walls and water block it. This changes nothing.
     *
     * @param fromX horizontal start position in world pixels
     * @param fromY vertical start position in world pixels
     * @param toX   horizontal end position in world pixels
     * @param toY   vertical end position in world pixels
     * @return true if the line is clear; false if terrain blocks it, or if either point is
     *         outside the arena or not finite
     */
    boolean hasLineOfSight(double fromX, double fromY, double toX, double toY);
}
