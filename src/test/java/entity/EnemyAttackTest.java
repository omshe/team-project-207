package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks an enemy's type ID, timed attack swing and facing helpers. */
class EnemyAttackTest {
    private final Enemy enemy = new Enemy("orc", 100, 100, 50, 42, 1.2, 5);

    @Test
    void enemiesCarryTheirTypeId() {
        assertEquals("orc", enemy.getTypeId());
        assertEquals(Enemy.DEFAULT_TYPE_ID, new Enemy(0, 0, 56, 34, 2).getTypeId());
        assertEquals("slime", new Enemy(0, 0, 56, 34, 2, 3).getTypeId());
    }

    @Test
    void rejectsBlankTypeIds() {
        assertThrows(IllegalArgumentException.class, () -> new Enemy(" ", 0, 0, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Enemy(null, 0, 0, 1, 1, 1, 1));
    }

    @Test
    void swingStrikesOnItsStrikeTickAndEndsAfterItsDuration() {
        enemy.startAttack(3, 5);
        assertTrue(enemy.isAttacking());
        assertEquals(0, enemy.getTicksIntoAttack());

        assertFalse(enemy.advanceAttack());
        assertFalse(enemy.advanceAttack());
        assertTrue(enemy.advanceAttack());
        assertEquals(3, enemy.getTicksIntoAttack());
        assertFalse(enemy.advanceAttack());
        assertTrue(enemy.isAttacking());
        assertFalse(enemy.advanceAttack());

        assertFalse(enemy.isAttacking());
        assertEquals(0, enemy.getTicksIntoAttack());
        assertFalse(enemy.advanceAttack());
    }

    @Test
    void startingSwingStopsTheEnemyAndSecondStartIsIgnored() {
        enemy.pursue(new Hitbox(400, 100, 48, 48));
        assertTrue(enemy.isMoving());

        enemy.startAttack(2, 4);
        enemy.advanceAttack();
        enemy.startAttack(1, 1);

        assertFalse(enemy.isMoving());
        assertTrue(enemy.advanceAttack());
    }

    @Test
    void defeatCancelsTheSwingAndBlocksNewOnes() {
        enemy.startAttack(2, 4);

        enemy.defeat();
        enemy.startAttack(2, 4);

        assertFalse(enemy.isAttacking());
        assertFalse(enemy.advanceAttack());
    }

    @Test
    void rejectsSwingsThatDoNotStrikeWithinTheirDuration() {
        assertThrows(IllegalArgumentException.class, () -> enemy.startAttack(0, 4));
        assertThrows(IllegalArgumentException.class, () -> enemy.startAttack(5, 4));
    }

    @Test
    void facesTargetWithoutMoving() {
        enemy.faceToward(new Hitbox(0, 100, 10, 10));
        assertTrue(enemy.isFacingLeft());
        assertEquals(100, enemy.getX());

        enemy.faceToward(new Hitbox(500, 100, 10, 10));
        assertFalse(enemy.isFacingLeft());
    }

    @Test
    void standStillClearsMoving() {
        enemy.pursue(new Hitbox(400, 100, 48, 48));

        enemy.standStill();

        assertFalse(enemy.isMoving());
    }
}
