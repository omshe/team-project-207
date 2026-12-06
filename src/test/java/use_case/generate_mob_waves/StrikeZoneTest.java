package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.Hitbox;
import org.junit.jupiter.api.Test;

/** Checks the narrow, aimed strip a directional blow hits. */
class StrikeZoneTest {
    private static final double TOLERANCE = 1e-9;
    private final StrikeZone zone = new StrikeZone(40, 28);

    /** A 63 x 57 boss at (100, 100): centre (131.5, 128.5), right edge 163, bottom 157. */
    private static Enemy boss() {
        return new Enemy("werebear", 100, 100, 63, 57, 1, 20);
    }

    private static void assertBox(double x, double y, double width, double height, Hitbox box) {
        assertEquals(x, box.getX(), TOLERANCE);
        assertEquals(y, box.getY(), TOLERANCE);
        assertEquals(width, box.getWidth(), TOLERANCE);
        assertEquals(height, box.getHeight(), TOLERANCE);
    }

    @Test
    void stripRunsFromTheCentrePastTheEdgeItAimsAt() {
        Enemy boss = boss();
        boss.aimAt(400, 128.5);
        assertBox(131.5, 114.5, 71.5, 28, zone.lockedFor(boss));

        boss.aimAt(-400, 128.5);
        assertBox(60, 114.5, 71.5, 28, zone.lockedFor(boss));

        boss.aimAt(131.5, 400);
        assertBox(117.5, 128.5, 28, 68.5, zone.lockedFor(boss));

        boss.aimAt(131.5, -400);
        assertBox(117.5, 60, 28, 68.5, zone.lockedFor(boss));
    }

    @Test
    void stripIsCentredOnTheAimButKeptWithinTheBody() {
        Enemy boss = boss();
        boss.aimAt(400, 140);
        assertEquals(126, zone.lockedFor(boss).getY(), TOLERANCE);

        // Mostly to the right but far below: the strip sits at the boss's bottom edge.
        boss.aimAt(500, 300);
        assertEquals(157 - 14, zone.lockedFor(boss).getY(), TOLERANCE);
    }

    @Test
    void wouldHitPlayerInLineButNotOneWellOffToTheSide() {
        Enemy boss = boss();

        assertTrue(zone.wouldHit(boss, new Hitbox(190, 104, 48, 48)));
        // In reach, but beside the strip: its top is 24 px above the boss's top.
        assertFalse(zone.wouldHit(boss, new Hitbox(185, 28, 48, 48)));
        // In line, but past the reach.
        assertFalse(zone.wouldHit(boss, new Hitbox(210, 104, 48, 48)));
        assertEquals(40, zone.getReach(), TOLERANCE);
    }

    @Test
    void playerOnTheBossCentreIsHit() {
        Enemy boss = boss();
        Hitbox onTop = new Hitbox(107.5, 104.5, 48, 48);

        assertTrue(zone.wouldHit(boss, onTop));
    }

    @Test
    void rejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new StrikeZone(-1, 28));
        assertThrows(IllegalArgumentException.class, () -> new StrikeZone(Double.NaN, 28));
        assertThrows(IllegalArgumentException.class, () -> new StrikeZone(40, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new StrikeZone(40, Double.POSITIVE_INFINITY));
    }
}
