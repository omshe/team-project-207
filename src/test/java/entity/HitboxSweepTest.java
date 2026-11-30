package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks swept contact: when a moving box first touches a still one along its path. */
class HitboxSweepTest {
    private final Hitbox player = new Hitbox(456, 296, 48, 48);

    @Test
    void headOnMoverTouchesPartWayAlongItsPath() {
        Hitbox arrow = new Hitbox(436, 315, 10, 10);

        assertEquals(0.5, arrow.firstContactAlong(20, 0, player), 1e-3);
    }

    @Test
    void diagonalMoverCannotSlipPastCorners() {
        // Neither end of this step touches the player, but the path crosses its corner.
        Hitbox arrow = new Hitbox(444, 341.5, 10, 10);
        Hitbox end = new Hitbox(444 + 3.5355, 341.5 + 3.5355, 10, 10);
        assertFalse(arrow.touches(player));
        assertFalse(end.touches(player));

        assertTrue(arrow.firstContactAlong(3.5355, 3.5355, player) <= 1);
    }

    @Test
    void moverThatPassesByNeverTouches() {
        Hitbox arrow = new Hitbox(400, 200, 10, 10);

        assertEquals(Double.POSITIVE_INFINITY, arrow.firstContactAlong(100, 0, player));
    }

    @Test
    void moverThatStopsShortNeverTouches() {
        Hitbox arrow = new Hitbox(400, 315, 10, 10);

        assertEquals(Double.POSITIVE_INFINITY, arrow.firstContactAlong(20, 0, player));
    }

    @Test
    void boxesAlreadyTouchingContactAtTheStart() {
        Hitbox arrow = new Hitbox(446, 315, 10, 10);

        assertEquals(0, arrow.firstContactAlong(5, 0, player));
        assertEquals(0, arrow.firstContactAlong(0, 0, player));
    }

    @Test
    void stillBoxApartNeverTouches() {
        assertEquals(Double.POSITIVE_INFINITY,
                new Hitbox(0, 0, 10, 10).firstContactAlong(0, 0, player));
    }
}
