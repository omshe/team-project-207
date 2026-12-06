package view;

import java.awt.Rectangle;
import java.awt.geom.Point2D;

/**
 * Where things stand on one tutorial spell card's little stage: its edges, the ground the
 * figures stand on, and the tip of the wizard's staff, where spells sent ahead start.
 */
final class DemoStage {
    private final Rectangle bounds;
    private final int groundY;
    private final Point2D staffTip;

    /**
     * Records a stage.
     *
     * @param bounds   the stage's edges on screen; copied
     * @param groundY  screen y of the ground the wizard stands on
     * @param staffTip screen point of the staff's tip on the frame a spell is released; copied
     */
    DemoStage(Rectangle bounds, int groundY, Point2D staffTip) {
        this.bounds = new Rectangle(bounds);
        this.groundY = groundY;
        this.staffTip = new Point2D.Double(staffTip.getX(), staffTip.getY());
    }

    /**
     * Returns a point across the stage, for placing targets.
     *
     * @param share how far across, from 0 (left edge) to 1 (right edge)
     * @return the screen x that far across
     */
    double across(double share) {
        return bounds.getX() + bounds.getWidth() * share;
    }

    /**
     * Returns the ground the wizard stands on.
     *
     * @return its screen y
     */
    int groundY() {
        return groundY;
    }

    /**
     * Returns where spells sent ahead leave the staff.
     *
     * @return a copy of the tip's screen point
     */
    Point2D staffTip() {
        return new Point2D.Double(staffTip.getX(), staffTip.getY());
    }
}
