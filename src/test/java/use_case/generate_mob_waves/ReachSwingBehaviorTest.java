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
 * Checks the orc's behaviour: chase until within one tile, then a slow, telegraphed swing that
 * only lands if the player is still within reach on the strike tick.
 */
class ReachSwingBehaviorTest {
    private static final int DAMAGE = 3;
    private static final double REACH = 32;
    private static final int STRIKE = 4;
    private static final int SWING = 6;
    private static final int COOLDOWN = 10;

    private Hitbox player = new Hitbox(300, 100, 48, 48);
    private final List<Integer> hits = new ArrayList<>();
    private final ReachSwingBehavior behavior =
            new ReachSwingBehavior(DAMAGE, REACH, STRIKE, SWING, COOLDOWN);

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
            hits.add(damage);
        }

        @Override
        public void shovePlayer(Hitbox source) {
            throw new AssertionError("orcs never shove");
        }

        @Override
        public boolean hasGroundPath(Hitbox from, Hitbox to) {
            return true;
        }

        @Override
        public void fireProjectile(EnemyProjectile projectile) {
            throw new AssertionError("melee mobs never shoot");
        }
    };

    /** An orc whose right edge is {@code gap} pixels left of the player. */
    private Enemy orcWithGap(double gap) {
        return new Enemy("orc", 300 - gap - 50, 103, 50, 42, 1.2, 5);
    }

    @Test
    void chasesWhileThePlayerIsOutOfReach() {
        Enemy orc = orcWithGap(100);

        behavior.act(orc, context);

        assertEquals(300 - 100 - 50 + 1.2, orc.getX(), 1e-9);
        assertFalse(orc.isAttacking());
    }

    @Test
    void startsSwingingFromOneTileAwayInsteadOfWalkingCloser() {
        Enemy orc = orcWithGap(30);
        final double startX = orc.getX();

        behavior.act(orc, context);

        assertTrue(orc.isAttacking());
        assertFalse(orc.isMoving());
        assertEquals(startX, orc.getX());
        assertTrue(hits.isEmpty(), "the wind-up must not hit yet");
    }

    @Test
    void blowLandsOnTheStrikeTickIfThePlayerStaysInReach() {
        Enemy orc = orcWithGap(30);
        behavior.act(orc, context);

        for (int tick = 1; tick < STRIKE; tick++) {
            behavior.act(orc, context);
            assertTrue(hits.isEmpty(), "hit early on tick " + tick);
        }
        behavior.act(orc, context);

        assertEquals(List.of(DAMAGE), hits);
    }

    @Test
    void playerWhoStepsBackDuringTheWindUpDodgesTheBlow() {
        Enemy orc = orcWithGap(30);
        behavior.act(orc, context);

        player = new Hitbox(360, 100, 48, 48);
        for (int tick = 0; tick < SWING; tick++) {
            behavior.act(orc, context);
        }

        assertTrue(hits.isEmpty());
    }

    @Test
    void standsStillForTheWholeSwingThenChasesAgain() {
        Enemy orc = orcWithGap(30);
        double startX = orc.getX();
        behavior.act(orc, context);
        player = new Hitbox(400, 100, 48, 48);

        for (int tick = 0; tick < SWING; tick++) {
            behavior.act(orc, context);
            if (tick < SWING - 1) {
                assertEquals(startX, orc.getX(), "moved during the swing, tick " + tick);
            }
        }
        behavior.act(orc, context);

        assertTrue(orc.getX() > startX);
    }

    @Test
    void swingsAreSlowBecauseOfTheCooldown() {
        Enemy orc = orcWithGap(30);
        int swingsStarted = 0;
        for (int tick = 0; tick < 3 * COOLDOWN; tick++) {
            boolean wasSwinging = orc.isAttacking();
            behavior.act(orc, context);
            if (!wasSwinging && orc.isAttacking()) {
                swingsStarted = swingsStarted + 1;
            }
        }

        // One swing per COOLDOWN ticks: on ticks 0, 10 and 20.
        assertEquals(3, swingsStarted);
        assertEquals(List.of(DAMAGE, DAMAGE, DAMAGE), hits);
    }

    @Test
    void turnsToFaceThePlayerWhenSwinging() {
        Enemy orc = new Enemy("orc", 360, 103, 50, 42, 1.2, 5);
        player = new Hitbox(300, 100, 48, 48);

        behavior.act(orc, context);

        assertTrue(orc.isFacingLeft());
    }

    @Test
    void rejectsSwingsThatCannotWork() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(-1, 32, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(1, -1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(1, Double.NaN, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(1, 32, 0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(1, 32, 3, 2, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ReachSwingBehavior(1, 32, 1, 1, -1));
    }
}
