package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.Hitbox;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that combined spawn strategies offer their candidates in order of preference. */
class FirstAvailableSpawnPositionStrategyTest {
    private final Hitbox first = new Hitbox(1, 1, 10, 10);
    private final Hitbox second = new Hitbox(2, 2, 10, 10);
    private final Hitbox third = new Hitbox(3, 3, 10, 10);

    @Test
    void candidatesComeInTheOrderTheStrategiesWereGiven() {
        FirstAvailableSpawnPositionStrategy combined = new FirstAvailableSpawnPositionStrategy(
                (width, height, worldWidth, worldHeight, player) -> List.of(first, second),
                (width, height, worldWidth, worldHeight, player) -> List.of(third));

        assertEquals(List.of(first, second, third),
                combined.proposeCandidates(10, 10, 100, 100, first));
    }

    @Test
    void anEmptyPreferredStrategyFallsThroughToTheNext() {
        FirstAvailableSpawnPositionStrategy combined = new FirstAvailableSpawnPositionStrategy(
                (width, height, worldWidth, worldHeight, player) -> List.of(),
                (width, height, worldWidth, worldHeight, player) -> List.of(third));

        assertEquals(List.of(third), combined.proposeCandidates(10, 10, 100, 100, first));
    }

    @Test
    void needsAtLeastOneStrategy() {
        assertThrows(IllegalArgumentException.class,
                () -> new FirstAvailableSpawnPositionStrategy());
    }
}
