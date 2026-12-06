package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks an enemy's one-way rage, named attacks and named cooldowns. */
class EnemyRageAndNamedAttacksTest {
    private static final double TOLERANCE = 1e-9;

    private Enemy bear() {
        return new Enemy("werebear", 0, 0, 63, 57, 1.3, 10);
    }

    @Test
    void enragingMultipliesTheSpeedOnce() {
        Enemy enemy = bear();

        enemy.enrage(2);
        enemy.enrage(2);

        assertTrue(enemy.isEnraged());
        assertEquals(2.6, enemy.getSpeed(), TOLERANCE);
    }

    @Test
    void defeatedEnemyCannotBecomeEnraged() {
        Enemy enemy = bear();
        enemy.defeat();

        enemy.enrage(2);

        assertFalse(enemy.isEnraged());
        assertEquals(1.3, enemy.getSpeed(), TOLERANCE);
    }

    @Test
    void enragingRejectsSlowingDownOrNonFiniteMultipliers() {
        Enemy enemy = bear();

        assertThrows(IllegalArgumentException.class, () -> enemy.enrage(0.5));
        assertThrows(IllegalArgumentException.class, () -> enemy.enrage(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> enemy.enrage(Double.POSITIVE_INFINITY));
    }

    @Test
    void namedAttackCarriesItsNameOnlyWhileItLasts() {
        Enemy enemy = bear();
        assertEquals("", enemy.getAttackId());

        enemy.startAttack("slam", 1, 2);
        assertEquals("slam", enemy.getAttackId());
        enemy.advanceAttack();
        enemy.advanceAttack();

        assertFalse(enemy.isAttacking());
        assertEquals("", enemy.getAttackId());
    }

    @Test
    void unnamedAttackUsesTheDefaultName() {
        Enemy enemy = bear();

        enemy.startAttack(1, 2);

        assertEquals(Enemy.DEFAULT_ATTACK_ID, enemy.getAttackId());
    }

    @Test
    void attackNeedsName() {
        Enemy enemy = bear();

        assertThrows(IllegalArgumentException.class, () -> enemy.startAttack(null, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> enemy.startAttack(" ", 1, 2));
    }

    @Test
    void namedCooldownCountsDownWithTheAttackCooldown() {
        Enemy enemy = bear();
        assertFalse(enemy.hasStartedCooldown("slam"));
        assertTrue(enemy.isCooldownOver("slam"));

        enemy.startCooldown("slam", 2);
        assertTrue(enemy.hasStartedCooldown("slam"));
        assertFalse(enemy.isCooldownOver("slam"));
        enemy.advanceAttackCooldown();
        assertFalse(enemy.isCooldownOver("slam"));
        enemy.advanceAttackCooldown();
        assertTrue(enemy.isCooldownOver("slam"));

        // A finished cooldown stays at zero.
        enemy.advanceAttackCooldown();
        assertTrue(enemy.isCooldownOver("slam"));
        assertTrue(enemy.isReadyToAttack());
    }

    @Test
    void namedCooldownRejectsBadNamesAndNegativeTicks() {
        Enemy enemy = bear();

        assertThrows(IllegalArgumentException.class, () -> enemy.startCooldown(null, 1));
        assertThrows(IllegalArgumentException.class, () -> enemy.startCooldown("", 1));
        assertThrows(IllegalArgumentException.class, () -> enemy.startCooldown("slam", -1));
    }
}
