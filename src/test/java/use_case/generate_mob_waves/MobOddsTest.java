package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Checks how a mob's chance grows from wave to wave and stops at its cap. */
class MobOddsTest {
    private final MobOdds archers = new MobOdds(0.35, 0.02, 0.50);

    @Test
    void startsAtItsStartAndGrowsEachWave() {
        assertEquals(0.35, archers.chanceAt(0), 1e-9);
        assertEquals(0.37, archers.chanceAt(1), 1e-9);
        assertEquals(0.43, archers.chanceAt(4), 1e-9);
    }

    @Test
    void stopsAtItsCap() {
        assertEquals(0.49, archers.chanceAt(7), 1e-9);
        assertEquals(0.50, archers.chanceAt(8), 1e-9);
        assertEquals(0.50, archers.chanceAt(1000), 1e-9);
        assertEquals(0.50, archers.getCap());
    }

    @Test
    void negativeWaveCountsUseTheStart() {
        assertEquals(0.35, archers.chanceAt(-3), 1e-9);
    }

    @Test
    void fixedOddsNeverChange() {
        MobOdds fixed = MobOdds.fixed(0.25);

        assertEquals(0.25, fixed.chanceAt(0), 1e-9);
        assertEquals(0.25, fixed.chanceAt(50), 1e-9);
        assertEquals(0.25, fixed.getCap());
    }

    @Test
    void rejectsOddsThatCannotWork() {
        assertThrows(IllegalArgumentException.class, () -> new MobOdds(-0.1, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new MobOdds(0.1, -0.01, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new MobOdds(0.6, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new MobOdds(0.1, 0, 1.1));
        assertThrows(IllegalArgumentException.class,
                () -> new MobOdds(Double.NaN, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> MobOdds.fixed(1.5));
    }
}
