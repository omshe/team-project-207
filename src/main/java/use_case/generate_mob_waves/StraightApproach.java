package use_case.generate_mob_waves;

import entity.Hitbox;

/**
 * Decides whether a mob can reach the target by walking straight at it, the way direct
 * chasing does. Route-finding uses this both to skip routing when the way is clear and to
 * choose the cells next to the target that a route may end on.
 */
final class StraightApproach {
    /** The mob's box is checked this many times per cell travelled, so no wall is skipped. */
    private static final int CHECKS_PER_CELL = 4;

    private StraightApproach() {
    }

    /**
     * Returns whether a mob could slide its box straight toward the target's centre, on
     * standable ground the whole way, until it touches the target.
     *
     * @param body     the mob's hitbox where it starts
     * @param target   the hitbox to reach
     * @param terrain  where mobs could stand on the map alone
     * @param cellSize the map's cell side, in pixels; sets how often the way is checked
     * @return {@code true} if every position checked on the way is standable
     */
    static boolean isClear(Hitbox body, Hitbox target, StandableArea terrain, double cellSize) {
        double deltaX = target.getCenterX() - body.getCenterX();
        double deltaY = target.getCenterY() - body.getCenterY();
        double contact = Math.min(1, body.firstContactAlong(deltaX, deltaY, target));
        double length = Math.hypot(deltaX, deltaY) * contact;
        int checks = (int) Math.ceil(length * CHECKS_PER_CELL / cellSize);
        for (int check = 1; check <= checks; check++) {
            double fraction = contact * check / checks;
            Hitbox along = new Hitbox(body.getX() + deltaX * fraction,
                    body.getY() + deltaY * fraction, body.getWidth(), body.getHeight());
            if (!terrain.isStandable(along)) {
                return false;
            }
        }
        return true;
    }
}
