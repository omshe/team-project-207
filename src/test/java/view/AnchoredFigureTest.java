package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.geom.Point2D;
import org.junit.jupiter.api.Test;

/** Checks how points of a frame land on screen, facing either way. */
class AnchoredFigureTest {
    private static final double BODY_CENTER_X = 50;
    private static final int FEET_ROW = 60;
    private static final int SCALE = 2;
    private static final int CENTER_X = 400;
    private static final int FEET_Y = 300;
    private static final int SHADOW = 20;

    @Test
    void theBodyCentreAndFeetLandOnTheGivenPoint() {
        AnchoredFigure figure = new AnchoredFigure(BODY_CENTER_X, FEET_ROW, SCALE, false,
                SHADOW);

        Point2D feet = figure.toScreen(BODY_CENTER_X, FEET_ROW, CENTER_X, FEET_Y);

        assertEquals(CENTER_X, feet.getX(), 0.001);
        assertEquals(FEET_Y, feet.getY(), 0.001);
    }

    @Test
    void pointsAheadOfTheBodyAreScaledAndMirroredWhenFacingLeft() {
        AnchoredFigure right = new AnchoredFigure(BODY_CENTER_X, FEET_ROW, SCALE, false,
                SHADOW);
        AnchoredFigure left = new AnchoredFigure(BODY_CENTER_X, FEET_ROW, SCALE, true, SHADOW);

        Point2D aheadRight = right.toScreen(BODY_CENTER_X + 10, FEET_ROW - 5, CENTER_X, FEET_Y);
        Point2D aheadLeft = left.toScreen(BODY_CENTER_X + 10, FEET_ROW - 5, CENTER_X, FEET_Y);

        assertEquals(CENTER_X + 10 * SCALE, aheadRight.getX(), 0.001);
        assertEquals(CENTER_X - 10 * SCALE, aheadLeft.getX(), 0.001);
        assertEquals(FEET_Y - 5 * SCALE, aheadRight.getY(), 0.001);
        assertEquals(FEET_Y - 5 * SCALE, aheadLeft.getY(), 0.001);
    }
}
