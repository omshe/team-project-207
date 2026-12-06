package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Hitbox;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Checks that near-player spawns land just outside the player-centred view, all around it. */
class NearPlayerSpawnPositionStrategyTest {
    private static final double VIEW_WIDTH = 960;
    private static final double VIEW_HEIGHT = 640;
    private static final double MARGIN = 32;
    private static final double BAND = 128;
    private final Hitbox player = new Hitbox(1408, 1152, 48, 48);

    private List<Hitbox> candidates(long seed) {
        return new NearPlayerSpawnPositionStrategy(new Random(seed), VIEW_WIDTH, VIEW_HEIGHT,
                MARGIN, BAND, 400).proposeCandidates(56, 34, 3072, 2048, player);
    }

    /** Gap between a spot and the view rectangle (negative if the spot is inside the view). */
    private double gapFromView(Hitbox spot) {
        Hitbox view = new Hitbox(player.getCenterX() - VIEW_WIDTH / 2,
                player.getCenterY() - VIEW_HEIGHT / 2, VIEW_WIDTH, VIEW_HEIGHT);
        return spot.separationFrom(view);
    }

    @Test
    void everySpotIsFullyOffScreenButWithinTheBand() {
        for (Hitbox spot : candidates(1)) {
            double gap = gapFromView(spot);
            assertTrue(gap >= MARGIN - 1e-9, "spot too close to the view: " + gap);
            assertTrue(gap <= MARGIN + BAND + 1e-9, "spot too far from the view: " + gap);
            assertEquals(56, spot.getWidth());
            assertEquals(34, spot.getHeight());
        }
    }

    @Test
    void spotsSurroundThePlayerOnAllFourSides() {
        int above = 0;
        int below = 0;
        int left = 0;
        int right = 0;
        for (Hitbox spot : candidates(2)) {
            if (spot.getBottom() <= player.getCenterY() - VIEW_HEIGHT / 2) {
                above++;
            } else if (spot.getY() >= player.getCenterY() + VIEW_HEIGHT / 2) {
                below++;
            } else if (spot.getRight() <= player.getCenterX() - VIEW_WIDTH / 2) {
                left++;
            } else {
                right++;
            }
        }
        assertTrue(above > 0 && below > 0 && left > 0 && right > 0,
                above + " " + below + " " + left + " " + right);
    }

    @Test
    void sameSeedGivesTheSameSpots() {
        List<Hitbox> first = candidates(7);
        List<Hitbox> second = candidates(7);

        assertEquals(first.size(), second.size());
        for (int index = 0; index < first.size(); index++) {
            assertEquals(first.get(index).getX(), second.get(index).getX());
            assertEquals(first.get(index).getY(), second.get(index).getY());
        }
    }

    @Test
    void proposesTheRequestedNumberOfSpots() {
        assertEquals(400, candidates(3).size());
    }

    @Test
    void rejectsSettingsThatCannotWork() {
        Random random = new Random();
        assertThrows(IllegalArgumentException.class,
                () -> new NearPlayerSpawnPositionStrategy(random, 0, 640, 32, 128, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new NearPlayerSpawnPositionStrategy(random, 960, 640, -1, 128, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new NearPlayerSpawnPositionStrategy(random, 960, 640, 32, -1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new NearPlayerSpawnPositionStrategy(random, 960, 640, 32, 128, 0));
        assertThrows(IllegalArgumentException.class, () -> new NearPlayerSpawnPositionStrategy(
                random, Double.NaN, 640, 32, 128, 10));
        assertThrows(NullPointerException.class,
                () -> new NearPlayerSpawnPositionStrategy(null, 960, 640, 32, 128, 10));
    }
}
