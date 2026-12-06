package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks that every fifth wave swaps one slime for the boss, which grows tougher each time. */
class BossWaveRosterTest {
    private static final EnemyBehavior<CombatContext> IDLE =
            (enemy, context) -> enemy.standStill();
    private final EnemyKind slime = new EnemyKind("slime", 56, 34, 1.8, 1, IDLE);
    private final EnemyKind archer = new EnemyKind("archer", 42, 46, 1.5, 3, IDLE);
    private final EnemyKind boss = new EnemyKind("werebear", 63, 57, 1.3, 25, IDLE, true, 3);

    /** A roster that always returns the given line-up, trimmed to the wave's size. */
    private static WaveRoster fixed(List<EnemyKind> lineUp) {
        return new WaveRoster() {
            @Override
            public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
                return lineUp.subList(0, enemyCount);
            }

            @Override
            public List<EnemyKind> getKinds() {
                return List.of(lineUp.get(0));
            }
        };
    }

    private BossWaveRoster roster(List<EnemyKind> lineUp) {
        return new BossWaveRoster(fixed(lineUp), boss, slime, 5, 10);
    }

    @Test
    void everyChosenKindMatchesListedKindByTypeIdAndBehaviour() {
        EnemyBehavior<CombatContext> bossMoves = (enemy, context) -> enemy.standStill();
        EnemyKind distinctBoss = new EnemyKind("werebear", 63, 57, 1.3, 25, bossMoves, true, 3);
        WaveRoster inner = new WaveRoster() {
            @Override
            public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
                return List.of(archer, slime, slime).subList(0, enemyCount);
            }

            @Override
            public List<EnemyKind> getKinds() {
                return List.of(archer, slime);
            }
        };
        BossWaveRoster roster = new BossWaveRoster(inner, distinctBoss, slime, 5, 10);
        Map<String, EnemyKind> listed = new HashMap<>();
        for (EnemyKind kind : roster.getKinds()) {
            listed.put(kind.getTypeId(), kind);
        }

        // Wave 10's boss is a tougher copy, yet it still matches the listed boss by type ID.
        for (int waveNumber = 4; waveNumber <= 10; waveNumber++) {
            for (EnemyKind chosen : roster.chooseKinds(waveNumber, 3)) {
                EnemyKind match = listed.get(chosen.getTypeId());
                assertSame(match.getBehavior(), chosen.getBehavior());
            }
        }
        assertEquals(3, listed.size());
    }

    @Test
    void ordinaryWavesAreUnchanged() {
        BossWaveRoster roster = roster(List.of(archer, slime, slime));

        assertEquals(List.of(archer, slime, slime), roster.chooseKinds(4, 3));
        assertFalse(roster.isBossWave(4));
        assertFalse(roster.isBossWave(0));
    }

    @Test
    void bossWaveReplacesTheFirstSlimeAndKeepsEverythingElse() {
        BossWaveRoster roster = roster(List.of(archer, slime, slime));

        List<EnemyKind> kinds = roster.chooseKinds(5, 3);

        assertTrue(roster.isBossWave(5));
        assertSame(archer, kinds.get(0));
        assertEquals("werebear", kinds.get(1).getTypeId());
        assertSame(slime, kinds.get(2));
        assertEquals(25, kinds.get(1).getMaxHealth());
    }

    @Test
    void bossWaveWithoutSlimesReplacesTheLastMob() {
        BossWaveRoster roster = roster(List.of(archer, archer));

        List<EnemyKind> kinds = roster.chooseKinds(5, 2);

        assertSame(archer, kinds.get(0));
        assertEquals("werebear", kinds.get(1).getTypeId());
    }

    @Test
    void bossGainsHealthEachTimeItReturns() {
        BossWaveRoster roster = roster(List.of(slime));

        assertEquals(35, roster.chooseKinds(10, 1).get(0).getMaxHealth());
        assertEquals(45, roster.chooseKinds(15, 1).get(0).getMaxHealth());
        assertEquals(Integer.MAX_VALUE,
                new BossWaveRoster(fixed(List.of(slime)), boss, slime, 1, Integer.MAX_VALUE)
                        .chooseKinds(3, 1).get(0).getMaxHealth());
    }

    @Test
    void kindsIncludeTheBoss() {
        assertEquals(List.of(slime, boss), roster(List.of(slime)).getKinds());
    }

    @Test
    void rejectsBadIntervalsHealthGainsAndClashingTypes() {
        WaveRoster inner = fixed(List.of(slime));

        assertThrows(IllegalArgumentException.class,
                () -> new BossWaveRoster(inner, boss, slime, 0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new BossWaveRoster(inner, boss, slime, 5, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new BossWaveRoster(inner, slime, slime, 5, 10));
        assertThrows(NullPointerException.class,
                () -> new BossWaveRoster(null, boss, slime, 5, 10));
        assertThrows(NullPointerException.class,
                () -> new BossWaveRoster(inner, null, slime, 5, 10));
        assertThrows(NullPointerException.class,
                () -> new BossWaveRoster(inner, boss, null, 5, 10));
    }

    @Test
    void kindCarriesItsBossFlagAndHealAcrossHealthChange() {
        EnemyKind tougher = boss.withMaxHealth(40);

        assertTrue(tougher.isBoss());
        assertEquals(3, tougher.getClearHeal());
        assertEquals(40, tougher.getMaxHealth());
        assertSame(boss.getBehavior(), tougher.getBehavior());
        assertFalse(slime.isBoss());
        assertEquals(0, slime.getClearHeal());
        assertThrows(IllegalArgumentException.class, () -> boss.withMaxHealth(0));
        assertThrows(IllegalArgumentException.class,
                () -> new EnemyKind("x", 1, 1, 1, 1, IDLE, false, -1));
    }
}
