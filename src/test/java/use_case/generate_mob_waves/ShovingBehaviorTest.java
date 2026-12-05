package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.Hitbox;
import org.junit.jupiter.api.Test;

/** Checks that a solid mob shoves a player who comes into contact, without hurting them. */
class ShovingBehaviorTest {
    private final RecordingCombatContext context =
            new RecordingCombatContext(new Hitbox(300, 100, 48, 48));
    private int innerTurns;
    private final ShovingBehavior behavior = new ShovingBehavior((enemy, turn) -> {
        innerTurns = innerTurns + 1;
        enemy.standStill();
    });

    private static Enemy bossWithGap(double gap) {
        return new Enemy("werebear", 300 - gap - 63, 95.5, 63, 57, 1, 25);
    }

    @Test
    void shovesTouchingPlayerAfterTheMobActsWithoutHurtingThem() {
        behavior.act(bossWithGap(0), context);

        assertEquals(1, innerTurns);
        assertEquals(1, context.shoves);
        assertTrue(context.hits.isEmpty());
    }

    @Test
    void shovesOncePerContactNotEveryTickItLasts() {
        Enemy boss = bossWithGap(0);

        // The player stays pinned against the boss: one shove, then it may steer away.
        behavior.act(boss, context);
        behavior.act(boss, context);
        behavior.act(boss, context);
        assertEquals(1, context.shoves);

        // Apart for a turn, then touching again: a new contact, so a new shove.
        RecordingCombatContext apart = new RecordingCombatContext(new Hitbox(400, 100, 48, 48));
        behavior.act(boss, apart);
        behavior.act(boss, context);
        assertEquals(2, context.shoves);
    }

    @Test
    void contactMidJumpDoesNotCountAsTouchingSoLandingOnPlayerShoves() {
        Enemy boss = bossWithGap(0);

        boss.setLift(10);
        behavior.act(boss, context);
        boss.setLift(0);
        behavior.act(boss, context);

        assertEquals(1, context.shoves);
    }

    @Test
    void leavesPlayerAloneWhenApartAirborneOrDefeated() {
        behavior.act(bossWithGap(5), context);

        Enemy jumping = bossWithGap(0);
        jumping.setLift(10);
        behavior.act(jumping, context);

        Enemy defeated = bossWithGap(0);
        defeated.defeat();
        behavior.act(defeated, context);

        assertEquals(3, innerTurns);
        assertEquals(0, context.shoves);
    }

    @Test
    void needsBehaviourToWrap() {
        assertThrows(NullPointerException.class, () -> new ShovingBehavior(null));
    }
}
