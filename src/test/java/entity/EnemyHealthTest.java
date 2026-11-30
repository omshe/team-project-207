package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks an enemy's health, damage and attack cooldown rules. */
class EnemyHealthTest {

    private static Enemy enemyWithHealth(int health) {
        return new Enemy(0, 0, 56, 34, 2, health);
    }

    @Test
    void startsAtFullHealthAndDefaultsToOne() {
        assertEquals(1, new Enemy(0, 0, 56, 34, 2).getHealth());
        assertEquals(1, new Enemy(0, 0, 56, 34, 2).getMaxHealth());
        assertEquals(3, enemyWithHealth(3).getHealth());
        assertEquals(3, enemyWithHealth(3).getMaxHealth());
    }

    @Test
    void damageLowersHealthWithoutDefeatingUntilZero() {
        Enemy enemy = enemyWithHealth(3);

        enemy.takeDamage(2);

        assertEquals(1, enemy.getHealth());
        assertFalse(enemy.isDefeated());
    }

    @Test
    void reachingZeroHealthDefeatsTheEnemy() {
        Enemy enemy = enemyWithHealth(3);

        enemy.takeDamage(3);

        assertEquals(0, enemy.getHealth());
        assertTrue(enemy.isDefeated());
        assertEquals(0, enemy.getTicksSinceDefeat());
    }

    @Test
    void overkillStopsAtZero() {
        Enemy enemy = enemyWithHealth(1);

        enemy.takeDamage(3);

        assertEquals(0, enemy.getHealth());
        assertTrue(enemy.isDefeated());
    }

    @Test
    void zeroDamageChangesNothing() {
        Enemy enemy = enemyWithHealth(2);

        enemy.takeDamage(0);

        assertEquals(2, enemy.getHealth());
        assertFalse(enemy.isDefeated());
    }

    @Test
    void defeatedEnemyIgnoresDamageAndKeepsItsTimer() {
        Enemy enemy = enemyWithHealth(2);
        enemy.defeat();
        enemy.advanceDefeatTimer();

        enemy.takeDamage(1);

        assertEquals(2, enemy.getHealth());
        assertEquals(1, enemy.getTicksSinceDefeat());
    }

    @Test
    void rejectsNegativeDamageAndTooLittleHealth() {
        Enemy enemy = enemyWithHealth(2);

        assertThrows(IllegalArgumentException.class, () -> enemy.takeDamage(-1));
        assertThrows(IllegalArgumentException.class, () -> enemyWithHealth(0));
    }

    @Test
    void newEnemyIsReadyToAttack() {
        assertTrue(enemyWithHealth(1).isReadyToAttack());
    }

    @Test
    void cooldownCountsDownToReady() {
        Enemy enemy = enemyWithHealth(1);

        enemy.startAttackCooldown(2);
        assertFalse(enemy.isReadyToAttack());
        enemy.advanceAttackCooldown();
        assertFalse(enemy.isReadyToAttack());
        enemy.advanceAttackCooldown();
        assertTrue(enemy.isReadyToAttack());
        enemy.advanceAttackCooldown();
        assertTrue(enemy.isReadyToAttack());
    }

    @Test
    void zeroCooldownLeavesTheEnemyReady() {
        Enemy enemy = enemyWithHealth(1);

        enemy.startAttackCooldown(0);

        assertTrue(enemy.isReadyToAttack());
    }

    @Test
    void defeatedEnemyNeverAttacks() {
        Enemy enemy = enemyWithHealth(1);

        enemy.takeDamage(1);

        assertFalse(enemy.isReadyToAttack());
    }

    @Test
    void rejectsNegativeCooldown() {
        Enemy enemy = enemyWithHealth(1);

        assertThrows(IllegalArgumentException.class, () -> enemy.startAttackCooldown(-1));
    }
}
