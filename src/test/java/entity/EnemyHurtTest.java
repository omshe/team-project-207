package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks an enemy's hurt flag and the timer the view uses to play its flinch once. */
class EnemyHurtTest {
    private Enemy orc() {
        return new Enemy("armored_orc", 0, 0, 50, 42, 1.2, 10);
    }

    @Test
    void newEnemyHasNeverBeenHurtAndItsTimerDoesNotCount() {
        Enemy enemy = orc();

        enemy.advanceHurtTimer();

        assertFalse(enemy.hasBeenHurt());
        assertEquals(0, enemy.getTicksSinceHurt());
    }

    @Test
    void survivingDamageMarksItHurtAndRestartsTheTimer() {
        Enemy enemy = orc();
        enemy.takeDamage(2);
        enemy.advanceHurtTimer();
        enemy.advanceHurtTimer();
        assertEquals(2, enemy.getTicksSinceHurt());

        enemy.takeDamage(1);

        assertTrue(enemy.hasBeenHurt());
        assertEquals(0, enemy.getTicksSinceHurt());
    }

    @Test
    void zeroOrLethalDamageDoesNotCountAsHurt() {
        Enemy enemy = orc();
        enemy.takeDamage(0);
        assertFalse(enemy.hasBeenHurt());

        enemy.takeDamage(10);

        assertTrue(enemy.isDefeated());
        assertFalse(enemy.hasBeenHurt());
    }
}
