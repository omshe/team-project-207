package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks what the Generate Mob Waves interactor does for bosses and hurt mobs: the bigger heal
 * for clearing a boss wave, counting the time since each mob was hurt, and reporting which mob
 * is a boss, which attack it plays and whether it is enraged.
 */
class BossWaveFlowTest {
    private final Shield shield = new Shield();

    private static final int USUAL_HEAL = 1;
    private static final int BOSS_HEAL = 3;
    private static final EnemyBehavior<CombatContext> IDLE =
            (enemy, context) -> enemy.standStill();

    private final Player player = new Player(456, 296, 48, 4, 10);
    private final EnemyWave wave = new EnemyWave();
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();
    private final EnemyKind slime = new EnemyKind("slime", 56, 34, 0, 1, IDLE);
    private final EnemyKind boss = new EnemyKind("werebear", 63, 57, 0, 4,
            (enemy, context) -> {
                if (!enemy.isAttacking()) {
                    enemy.startAttack("slam", 5, 9);
                }
            }, true, BOSS_HEAL);

    /** Every second wave is a boss wave: one slime and the boss. */
    private final GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(
            new GenerateMobWavesDataAccessInterface() {
                @Override
                public Player getPlayer() {
                    return player;
                }

                @Override
                public EnemyWave getEnemyWave() {
                    return wave;
                }

                @Override
                public boolean isWalkable(Hitbox area) {
                    return true;
                }

                @Override
                public Shield getShield() {
                    return shield;
                }
            },
            new GenerateMobWavesOutputBoundary() {
                @Override
                public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                    outputs.add(outputData);
                }

                @Override
                public void prepareFailView(GenerateMobWavesOutputData outputData,
                                            String message) {
                    outputs.add(outputData);
                }
            },
            new EdgeSpawnPositionStrategy(16),
            new MobWaveSettings(2, 56, 34, 0, 2, 0, 0, 2, USUAL_HEAL),
            new BossWaveRoster(new SingleKindRoster(slime), boss, slime, 2, 0),
            Knockback.none(), 960, 640);

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(1, 0));
    }

    /** Defeats the current wave; the next tick removes it and starts the next one. */
    private void clearWave() {
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.takeDamage(enemy.getHealth());
        }
    }

    private GenerateMobWavesOutputData last() {
        return outputs.get(outputs.size() - 1);
    }

    private EnemyOutputData lastBoss() {
        for (EnemyOutputData enemy : last().getEnemies()) {
            if (enemy.isBoss()) {
                return enemy;
            }
        }
        throw new AssertionError("no boss in the latest output");
    }

    @Test
    void clearingBossWaveHealsMoreThanOrdinaryOne() {
        player.takeDamage(8);
        tick();
        clearWave();
        tick();
        assertEquals(2, wave.getWaveNumber());
        assertEquals(USUAL_HEAL, last().getPlayerHealed());

        clearWave();
        tick();

        assertEquals(3, wave.getWaveNumber());
        assertEquals(BOSS_HEAL, last().getPlayerHealed());
        assertEquals(2 + USUAL_HEAL + BOSS_HEAL, player.getHealth());
    }

    @Test
    void outputMarksTheBossAndTheAttackItPlays() {
        tick();
        clearWave();
        tick();

        EnemyOutputData bossData = lastBoss();
        assertEquals("slam", bossData.getAttackId());
        assertFalse(bossData.isEnraged());
        for (EnemyOutputData enemy : last().getEnemies()) {
            if (!enemy.isBoss()) {
                assertEquals("", enemy.getAttackId());
            }
        }
    }

    @Test
    void hurtMobsCountTicksSinceTheirHurtAndReportIt() {
        tick();
        clearWave();
        tick();
        Enemy bossEnemy = null;
        for (Enemy enemy : wave.getActiveEnemies()) {
            if (enemy.getTypeId().equals("werebear")) {
                bossEnemy = enemy;
            }
        }
        bossEnemy.takeDamage(1);
        bossEnemy.enrage(1);

        tick();
        tick();

        EnemyOutputData bossData = lastBoss();
        assertTrue(bossData.hasBeenHurt());
        assertEquals(2, bossData.getTicksSinceHurt());
        assertTrue(bossData.isEnraged());
    }

    @Test
    void ordinaryOutputHasCalmStatus() {
        EnemyOutputData data = new EnemyOutputData(0, 0, 1, 1, false, false, false, 0, 1, 1,
                "slime", false, 0);

        assertEquals("", data.getAttackId());
        assertFalse(data.hasBeenHurt());
        assertEquals(0, data.getTicksSinceHurt());
        assertFalse(data.isEnraged());
        assertFalse(data.isBoss());
    }
}
