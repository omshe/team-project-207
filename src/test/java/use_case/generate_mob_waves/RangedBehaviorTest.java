package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import entity.MovementSpace;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks the skeleton archer's behaviour: keep its distance, draw its bow, and fire an arrow at
 * where the player is on the release tick.
 */
class RangedBehaviorTest {
    private static final double SHOOT_RANGE = 160;
    private static final double RETREAT_RANGE = 96;
    private static final int RELEASE = 3;
    private static final int SHOT = 5;
    private static final int COOLDOWN = 20;

    private Hitbox player = new Hitbox(476, 296, 48, 48);
    private final List<EnemyProjectile> arrows = new ArrayList<>();
    private final RangedBehavior behavior = new RangedBehavior(SHOOT_RANGE, RETREAT_RANGE,
            RELEASE, SHOT, COOLDOWN, new ArrowShot(2, 5, 10));

    private final CombatContext context = new CombatContext() {
        @Override
        public Hitbox getPlayerHitbox() {
            return player;
        }

        @Override
        public MovementSpace getMovementSpace() {
            return (current, next) -> true;
        }

        @Override
        public MovementSpace getGroundSpace() {
            return (current, next) -> true;
        }

        @Override
        public void chasePlayer(Enemy chaser) {
            chaser.pursue(player, getMovementSpace());
        }

        @Override
        public void hitPlayer(int damage, Hitbox source) {
            throw new AssertionError("archers only hurt with arrows");
        }

        @Override
        public void shovePlayer(Hitbox source) {
            throw new AssertionError("archers never shove");
        }

        @Override
        public boolean hasGroundPath(Hitbox from, Hitbox to) {
            return true;
        }

        @Override
        public void fireProjectile(EnemyProjectile projectile) {
            arrows.add(projectile);
        }
    };

    /** An archer whose centre is {@code distance} pixels left of the player's centre (500, 320). */
    private static Enemy archerAt(double distance) {
        return new Enemy("skeleton_archer", 500 - distance - 21, 320 - 23, 42, 46, 1.5, 3);
    }

    @Test
    void walksTowardPlayerBeyondShootingRange() {
        Enemy archer = archerAt(300);
        double startX = archer.getX();

        behavior.act(archer, context);

        assertEquals(startX + 1.5, archer.getX(), 1e-9);
        assertFalse(archer.isAttacking());
    }

    @Test
    void backsAwayFromPlayerWhoGetsTooClose() {
        Enemy archer = archerAt(60);
        archer.startAttackCooldown(COOLDOWN);
        double startX = archer.getX();

        behavior.act(archer, context);

        assertEquals(startX - 1.5, archer.getX(), 1e-9);
    }

    @Test
    void holdsItsGroundBetweenTheTwoRangesWhileReloading() {
        Enemy archer = archerAt(130);
        archer.startAttackCooldown(COOLDOWN);
        double startX = archer.getX();

        behavior.act(archer, context);

        assertEquals(startX, archer.getX());
        assertFalse(archer.isMoving());
        assertFalse(archer.isFacingLeft());
    }

    @Test
    void archerCentredOnThePlayerReleasesNoArrowBecauseThereIsNoDirection() {
        // The archer's centre is exactly the player's centre (500, 320).
        Enemy archer = new Enemy("skeleton_archer", 479, 297, 42, 46, 1.5, 3);

        for (int tick = 0; tick <= RELEASE; tick++) {
            behavior.act(archer, context);
        }

        assertTrue(arrows.isEmpty());
    }

    @Test
    void drawsItsBowThenFiresOneArrowAtThePlayerOnTheReleaseTick() {
        Enemy archer = archerAt(130);

        behavior.act(archer, context);
        assertTrue(archer.isAttacking());
        for (int tick = 1; tick < RELEASE; tick++) {
            behavior.act(archer, context);
            assertTrue(arrows.isEmpty(), "fired early on tick " + tick);
        }
        behavior.act(archer, context);

        assertEquals(1, arrows.size());
        EnemyProjectile arrow = arrows.get(0);
        assertEquals(5, arrow.getVelocityX(), 1e-9);
        assertEquals(0, arrow.getVelocityY(), 1e-9);
        assertEquals(2, arrow.getDamage());
        assertEquals(archer.getHitbox().getCenterX(), arrow.getHitbox().getCenterX(), 1e-9);
    }

    @Test
    void aimsAtWhereThePlayerIsWhenTheArrowFliesNotWhenItStartedDrawing() {
        Enemy archer = archerAt(130);
        behavior.act(archer, context);

        // The player steps straight down while the archer draws.
        player = new Hitbox(476, 426, 48, 48);
        for (int tick = 1; tick <= RELEASE; tick++) {
            behavior.act(archer, context);
        }

        EnemyProjectile arrow = arrows.get(0);
        assertTrue(arrow.getVelocityY() > 0);
        assertEquals(5, Math.hypot(arrow.getVelocityX(), arrow.getVelocityY()), 1e-9);
    }

    @Test
    void standsStillWhileDrawingAndShootsSlowly() {
        Enemy archer = archerAt(130);
        double startX = archer.getX();

        for (int tick = 0; tick < 3 * COOLDOWN; tick++) {
            behavior.act(archer, context);
        }

        assertEquals(startX, archer.getX());
        assertEquals(3, arrows.size());
    }

    @Test
    void rejectsSettingsThatCannotWork() {
        ArrowShot shot = new ArrowShot(2, 5, 10);
        assertThrows(IllegalArgumentException.class,
                () -> new RangedBehavior(0, 0, 1, 1, 1, shot));
        assertThrows(IllegalArgumentException.class,
                () -> new RangedBehavior(100, 100, 1, 1, 1, shot));
        assertThrows(IllegalArgumentException.class,
                () -> new RangedBehavior(100, 50, 0, 1, 1, shot));
        assertThrows(IllegalArgumentException.class,
                () -> new RangedBehavior(100, 50, 2, 1, 1, shot));
        assertThrows(IllegalArgumentException.class,
                () -> new RangedBehavior(100, 50, 1, 1, -1, shot));
        assertThrows(IllegalArgumentException.class, () -> new ArrowShot(-1, 5, 10));
        assertThrows(IllegalArgumentException.class, () -> new ArrowShot(1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ArrowShot(1, 5, 0));
        assertEquals(10, shot.getSize());
    }
}
