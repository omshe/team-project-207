package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises schedule invariants, fixed geometry and exact once-only landing consumption. */
class MeteorShowerTest {
    @Test
    void identityRetainsThePinnedStarLabel() {
        Spell spell = new MeteorShowerSpell();
        assertEquals("starburst", spell.getId());
        assertEquals("Meteor Shower", spell.getName());
    }

    @Test
    void referenceHasTwentyFourOrderedLandingsAndTheThreeRepeatedLocations() {
        List<MeteorShowerSettings.Landing> pattern = MeteorShowerSettings.referenceLandings();
        assertEquals(24, pattern.size());
        assertEquals(60, pattern.get(0).getDueTick());
        assertEquals(288, pattern.get(23).getDueTick());
        assertEquals(pattern.get(1).getOffsetX(), pattern.get(13).getOffsetX());
        assertEquals(pattern.get(1).getOffsetY(), pattern.get(13).getOffsetY());
        assertEquals(pattern.get(4).getOffsetX(), pattern.get(15).getOffsetX());
        assertEquals(pattern.get(6).getOffsetX(), pattern.get(17).getOffsetX());
        int previous = -1;
        for (MeteorShowerSettings.Landing landing : pattern) {
            assertTrue(landing.getDueTick() >= previous);
            assertTrue(Math.hypot(landing.getOffsetX(), landing.getOffsetY()) <= 240);
            previous = landing.getDueTick();
        }
        assertThrows(UnsupportedOperationException.class, pattern::clear);
    }

    @Test
    void settingsCopyTheirScheduleAndValidateEveryLimit() {
        List<MeteorShowerSettings.Landing> input = new ArrayList<>(List.of(landing(1, 0, 0)));
        MeteorShowerSettings settings = new MeteorShowerSettings(100, 40, 1, 6, input);
        input.clear();
        assertEquals(1, settings.getLandings().size());
        assertEquals(100, settings.getRadius());
        assertEquals(40, settings.getSplashSize());
        assertEquals(1, settings.getDamage());
        assertEquals(6, settings.getDurationTicks());
        assertThrows(UnsupportedOperationException.class, () -> settings.getLandings().clear());
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new MeteorShowerSettings(bad, 40, 1, 6, List.of(landing(1, 0, 0))));
            assertThrows(IllegalArgumentException.class,
                    () -> new MeteorShowerSettings(100, bad, 1, 6, List.of(landing(1, 0, 0))));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 0, 6, List.of(landing(1, 0, 0))));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 0, List.of(landing(1, 0, 0))));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 6, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 6, List.of(landing(6, 0, 0))));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 6, List.of(landing(1, 101, 0))));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 6,
                        List.of(landing(3, 0, 0), landing(1, 0, 0))));
        assertThrows(NullPointerException.class,
                () -> new MeteorShowerSettings(100, 40, 1, 6, null));
        assertThrows(IllegalArgumentException.class, () -> landing(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> landing(0, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> landing(0, 0, Double.NEGATIVE_INFINITY));
    }

    @Test
    void firstUpdateIsAgeZeroAndLandingsAreNeverConsumedTwice() {
        MeteorShower shower = shower(List.of(landing(1, 0, 0), landing(1, 5, 0)));
        shower.beginTick();
        assertEquals(0, shower.getAgeTicks());
        assertTrue(shower.takeDueLandings().isEmpty());
        shower.beginTick();
        assertEquals(2, shower.takeDueLandings().size());
        assertTrue(shower.takeDueLandings().isEmpty());
        for (int i = 0; i < 10; i++) {
            shower.beginTick();
        }
        assertTrue(shower.isExpired());
        assertEquals(6, shower.getAgeTicks());
        assertTrue(shower.takeDueLandings().isEmpty());
    }

    @Test
    void circleRejectsCornersAndTangenciesButIncludesPartialInteriorOverlap() {
        MeteorShower shower = shower(List.of(landing(1, 0, 0)));
        assertTrue(shower.overlapsArea(new Hitbox(495, 495, 10, 10)));
        assertTrue(shower.overlapsArea(new Hitbox(599, 495, 10, 10)));
        assertFalse(shower.overlapsArea(new Hitbox(600, 495, 10, 10)));
        assertFalse(shower.overlapsArea(new Hitbox(580, 580, 10, 10)));
        assertEquals(500, shower.getCenterX());
        assertEquals(500, shower.getCenterY());
        assertEquals(7, shower.getId());
        assertThrows(NullPointerException.class, () -> shower.overlapsArea(null));
    }

    @Test
    void invalidCastStateCannotBeConstructed() {
        MeteorShowerSettings settings = shower(List.of(landing(1, 0, 0))).getSettings();
        assertThrows(IllegalArgumentException.class, () -> new MeteorShower(-1, 0, 0, settings));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShower(0, Double.NaN, 0, settings));
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShower(0, 0, Double.POSITIVE_INFINITY, settings));
        assertThrows(NullPointerException.class, () -> new MeteorShower(0, 0, 0, null));
    }

    private static MeteorShower shower(List<MeteorShowerSettings.Landing> landings) {
        return new MeteorShower(7, 500, 500, new MeteorShowerSettings(100, 40, 1, 6, landings));
    }

    private static MeteorShowerSettings.Landing landing(int tick, double x, double y) {
        return new MeteorShowerSettings.Landing(tick, x, y);
    }
}
