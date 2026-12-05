package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the identity, geometry and age requirements of a meteor shower snapshot. */
class MeteorShowerOutputDataTest {
    /** A cast identity must not be negative. */
    @Test
    void negativeCastIdIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerOutputData(-1, 0, 0, 1, 0, List.of()));
    }

    /** A snapshot age must not be negative. */
    @Test
    void negativeAgeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new MeteorShowerOutputData(0, 0, 0, 1, -1, List.of()));
    }

    /** Either centre coordinate must reject NaN and either infinity independently. */
    @Test
    void nonFiniteCentreCoordinatesAreRejected() {
        for (double invalid : new double[] {
                Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new MeteorShowerOutputData(0, invalid, 0, 1, 0, List.of()));
            assertThrows(IllegalArgumentException.class,
                    () -> new MeteorShowerOutputData(0, 0, invalid, 1, 0, List.of()));
        }
    }

    /** Radius must be positive and finite. */
    @Test
    void nonPositiveOrNonFiniteRadiusIsRejected() {
        for (double invalid : new double[] {
                0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new MeteorShowerOutputData(0, 0, 0, invalid, 0, List.of()));
        }
    }

    /** Zero identity and age, finite negative positions and any positive radius are valid. */
    @Test
    void boundaryValuesRemainValid() {
        final MeteorShowerOutputData snapshot = assertDoesNotThrow(
                () -> new MeteorShowerOutputData(0, -1, -1, Double.MIN_VALUE, 0, List.of()));

        assertEquals(0, snapshot.getCastId());
        assertEquals(0, snapshot.getAgeTicks());
        assertEquals(-1, snapshot.getCenterX());
        assertEquals(-1, snapshot.getCenterY());
        assertEquals(Double.MIN_VALUE, snapshot.getRadius());
    }
}
