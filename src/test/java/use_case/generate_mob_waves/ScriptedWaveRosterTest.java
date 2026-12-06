package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Checks the scripted first three waves and the random mix after them. */
class ScriptedWaveRosterTest {
    private final EnemyBehavior<CombatContext> idle = (enemy, context) -> enemy.standStill();
    private final EnemyKind slime = new EnemyKind("slime", 56, 34, 1.8, 1, idle);
    private final EnemyKind archer = new EnemyKind("archer", 42, 46, 1.5, 3, idle);
    private final EnemyKind orc = new EnemyKind("orc", 50, 42, 1.2, 5, idle);
    private final ScriptedWaveRoster roster =
            new ScriptedWaveRoster(slime, archer, orc, new Random(7), 0.35, 0.25);

    private static int count(List<EnemyKind> kinds, EnemyKind kind) {
        int matches = 0;
        for (EnemyKind each : kinds) {
            if (each == kind) {
                matches = matches + 1;
            }
        }
        return matches;
    }

    @Test
    void firstWaveIsAllSlimes() {
        assertEquals(List.of(slime, slime, slime), roster.chooseKinds(1, 3));
    }

    @Test
    void secondWaveTurnsOneSlimeIntoAnArcher() {
        assertEquals(List.of(slime, slime, slime, archer), roster.chooseKinds(2, 4));
    }

    @Test
    void thirdWaveHasOneOrcOneArcherAndSlimesForTheRest() {
        assertEquals(List.of(slime, slime, slime, archer, orc), roster.chooseKinds(3, 5));
    }

    @Test
    void tinyScriptedWavesPreferTheArcher() {
        assertEquals(List.of(archer), roster.chooseKinds(2, 1));
        assertEquals(List.of(archer), roster.chooseKinds(3, 1));
        assertEquals(List.of(archer, orc), roster.chooseKinds(3, 2));
    }

    @Test
    void laterWavesFollowTheChances() {
        int archers = 0;
        int orcs = 0;
        int total = 0;
        for (int wave = 4; wave < 2004; wave++) {
            List<EnemyKind> kinds = roster.chooseKinds(wave, 10);
            assertEquals(10, kinds.size());
            archers = archers + count(kinds, archer);
            orcs = orcs + count(kinds, orc);
            total = total + kinds.size();
        }

        assertEquals(0.35, (double) archers / total, 0.02);
        assertEquals(0.25, (double) orcs / total, 0.02);
    }

    /** Shares of archers and orcs over many slots of one wave number. */
    private static double[] shares(ScriptedWaveRoster roster, int waveNumber,
                                   EnemyKind archer, EnemyKind orc) {
        int archers = 0;
        int orcs = 0;
        int total = 0;
        for (int sample = 0; sample < 400; sample++) {
            List<EnemyKind> kinds = roster.chooseKinds(waveNumber, 10);
            archers = archers + count(kinds, archer);
            orcs = orcs + count(kinds, orc);
            total = total + kinds.size();
        }
        return new double[] {(double) archers / total, (double) orcs / total};
    }

    @Test
    void rampedOddsGrowEveryWaveUpToTheirCaps() {
        ScriptedWaveRoster ramping = new ScriptedWaveRoster(slime, archer, orc, new Random(3),
                new MobOdds(0.35, 0.02, 0.50), new MobOdds(0.25, 0.02, 0.40));

        final double[] wave4 = shares(ramping, 4, archer, orc);
        final double[] wave8 = shares(ramping, 8, archer, orc);
        final double[] wave20 = shares(ramping, 20, archer, orc);

        assertEquals(0.35, wave4[0], 0.03);
        assertEquals(0.25, wave4[1], 0.03);
        assertEquals(0.43, wave8[0], 0.03);
        assertEquals(0.33, wave8[1], 0.03);
        assertEquals(0.50, wave20[0], 0.03);
        assertEquals(0.40, wave20[1], 0.03);
    }

    @Test
    void rampedRosterKeepsTheScriptedWaves() {
        ScriptedWaveRoster ramping = new ScriptedWaveRoster(slime, archer, orc, new Random(3),
                new MobOdds(0.35, 0.02, 0.50), new MobOdds(0.25, 0.02, 0.40));

        assertEquals(List.of(slime, slime, slime), ramping.chooseKinds(1, 3));
        assertEquals(List.of(slime, slime, slime, archer), ramping.chooseKinds(2, 4));
        assertEquals(List.of(slime, slime, slime, archer, orc), ramping.chooseKinds(3, 5));
    }

    @Test
    void rejectsCapsThatAddUpToMoreThanOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScriptedWaveRoster(slime, archer, orc, new Random(),
                        new MobOdds(0.35, 0.02, 0.60), new MobOdds(0.25, 0.02, 0.50)));
    }

    @Test
    void sameSeedGivesTheSameWaves() {
        ScriptedWaveRoster again =
                new ScriptedWaveRoster(slime, archer, orc, new Random(7), 0.35, 0.25);

        assertEquals(roster.chooseKinds(4, 10), again.chooseKinds(4, 10));
    }

    @Test
    void zeroChancesKeepLaterWavesAllSlimes() {
        ScriptedWaveRoster calm =
                new ScriptedWaveRoster(slime, archer, orc, new Random(1), 0, 0);

        assertEquals(10, count(calm.chooseKinds(9, 10), slime));
    }

    @Test
    void listsAllThreeKinds() {
        assertEquals(List.of(slime, archer, orc), roster.getKinds());
    }

    @Test
    void rejectsBadChancesAndClashingTypes() {
        Random random = new Random();
        assertThrows(IllegalArgumentException.class,
                () -> new ScriptedWaveRoster(slime, archer, orc, random, -0.1, 0.2));
        assertThrows(IllegalArgumentException.class,
                () -> new ScriptedWaveRoster(slime, archer, orc, random, 0.7, 0.4));
        assertThrows(IllegalArgumentException.class,
                () -> new ScriptedWaveRoster(slime, slime, orc, random, 0.3, 0.3));
        assertThrows(NullPointerException.class,
                () -> new ScriptedWaveRoster(slime, archer, orc, null, 0.3, 0.3));
        assertTrue(true);
    }
}
