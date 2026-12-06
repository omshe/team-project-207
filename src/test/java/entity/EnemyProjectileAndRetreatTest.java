package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks mob missiles, the wave's list of them, and an enemy backing away from a threat. */
class EnemyProjectileAndRetreatTest {
    private final Hitbox threat = new Hitbox(300, 100, 48, 48);

    @Test
    void projectileFliesStraightAndCarriesItsDamage() {
        EnemyProjectile arrow = new EnemyProjectile(10, 20, 10, 10, 3, -4, 2);

        arrow.move();
        arrow.move();

        assertEquals(16, arrow.getHitbox().getX(), 1e-9);
        assertEquals(12, arrow.getHitbox().getY(), 1e-9);
        assertEquals(3, arrow.getVelocityX());
        assertEquals(-4, arrow.getVelocityY());
        assertEquals(2, arrow.getDamage());
    }

    @Test
    void rejectsBrokenProjectiles() {
        assertThrows(IllegalArgumentException.class,
                () -> new EnemyProjectile(0, 0, 0, 10, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new EnemyProjectile(0, 0, 10, 10, Double.NaN, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new EnemyProjectile(0, 0, 10, 10, 1, 1, -1));
    }

    @Test
    void nextStepReachShrinksOnlyWhenRangeRunsShort() {
        // 5 px steps with 12 px of range: two whole steps, then 2 px of the third.
        EnemyProjectile wave = new EnemyProjectile("shockwave", new Hitbox(0, 0, 10, 10), 3, 4,
                4, 12, true);

        assertEquals(1, wave.getNextStepReach(), 1e-9);
        wave.move();
        wave.move();
        assertEquals(0.4, wave.getNextStepReach(), 1e-9);
        wave.move();
        assertEquals(0, wave.getNextStepReach(), 1e-9);
        assertTrue(wave.hasFlownFullRange());
        EnemyProjectile arrow = new EnemyProjectile(0, 0, 10, 10, 3, 4, 2);
        arrow.move();
        assertEquals(1, arrow.getNextStepReach(), "an unlimited range never runs short");
    }

    @Test
    void waveKeepsItsMissilesSeparateFromItsEnemies() {
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(new Enemy(0, 0, 10, 10, 1)));
        EnemyProjectile arrow = new EnemyProjectile(0, 0, 10, 10, 1, 0, 2);

        wave.addEnemyProjectile(arrow);
        wave.getActiveEnemies().get(0).defeat();
        wave.removeEnemy(wave.getRemainingEnemies().get(0));

        assertTrue(wave.isCleared());
        assertEquals(List.of(arrow), wave.getEnemyProjectiles());
        assertTrue(wave.removeEnemyProjectile(arrow));
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertFalse(wave.removeEnemyProjectile(arrow));
    }

    @Test
    void retreatsStraightAwayFromTheThreat() {
        Enemy archer = new Enemy(100, 101, 42, 46, 1.5);

        archer.retreatFrom(threat, (current, next) -> true);

        assertEquals(98.5, archer.getX(), 1e-9);
        assertTrue(archer.isMoving());
        assertTrue(archer.isFacingLeft());
    }

    @Test
    void blockedRetreatSlidesAlongOneAxis() {
        Enemy archer = new Enemy(100, 150, 42, 46, 2);
        // Only purely vertical steps are allowed.
        MovementSpace verticalOnly = (current, next) -> next.getX() == current.getX();

        archer.retreatFrom(threat, verticalOnly);

        assertEquals(100, archer.getX(), 1e-9);
        assertTrue(archer.getY() > 150);
    }

    @Test
    void corneredRetreatStaysPut() {
        Enemy archer = new Enemy(100, 101, 42, 46, 2);

        archer.retreatFrom(threat, (current, next) -> false);

        assertEquals(100, archer.getX());
        assertFalse(archer.isMoving());
    }

    @Test
    void retreatFromExactlyOnTopBacksAwayFromItsFacing() {
        Enemy archer = new Enemy(303, 101, 42, 46, 2);

        archer.retreatFrom(threat, (current, next) -> true);

        assertEquals(301, archer.getX(), 1e-9);
    }

    @Test
    void retreatFromExactlyOnTopWhileFacingLeftBacksAwayToTheRight() {
        Enemy archer = new Enemy(303, 101, 42, 46, 2);
        archer.faceToward(new Hitbox(0, 101, 10, 10));

        archer.retreatFrom(threat, (current, next) -> true);

        assertEquals(305, archer.getX(), 1e-9);
    }

    @Test
    void blockedDiagonalRetreatSlidesHorizontallyFirst() {
        Enemy archer = new Enemy(100, 150, 42, 46, 2);
        // Only purely horizontal steps are allowed.
        MovementSpace horizontalOnly = (current, next) -> next.getY() == current.getY();

        archer.retreatFrom(threat, horizontalOnly);

        assertEquals(98, archer.getX(), 1e-9);
        assertEquals(150, archer.getY(), 1e-9);
        assertTrue(archer.isMoving());
    }

    @Test
    void defeatedEnemyDoesNotRetreat() {
        Enemy archer = new Enemy(100, 101, 42, 46, 2);
        archer.defeat();

        archer.retreatFrom(threat, (current, next) -> true);

        assertEquals(100, archer.getX());
    }
}
