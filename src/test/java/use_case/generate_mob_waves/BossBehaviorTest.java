package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.Hitbox;
import org.junit.jupiter.api.Test;

/**
 * Checks how the boss picks its move each tick: a shockwave slam or a leap at range, a swipe up
 * close, the lunge combo in between, a lockout after every move, squaring up to a player off
 * to one side, chasing otherwise, and a one-time enrage at half health.
 */
class BossBehaviorTest {
    private static final double TOLERANCE = 1e-9;
    private static final int ATTACK_COOLDOWN = 10;
    private static final int SLAM_COOLDOWN = 50;
    private static final int LEAP_COOLDOWN = 30;
    private static final int LOCKOUT = 5;
    private static final int ENRAGED_ATTACK_COOLDOWN = 4;
    private static final int ENRAGED_SLAM_COOLDOWN = 20;
    private static final int ENRAGED_LOCKOUT = 2;
    private static final StrikeZone CLAW = new StrikeZone(40, 28);

    private final RecordingCombatContext context =
            new RecordingCombatContext(new Hitbox(300, 100, 48, 48));
    private final StrikeMove swipe = new StrikeMove("swipe", 3, CLAW, 2, 3);
    private final LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
    private final SlamWaveMove slam = new SlamWaveMove("slam", 2, 3,
            new GroundWave("shockwave", 40, 5, 320, 4));
    private final LeapMove leap = new LeapMove("leap", 2, 16, 2, 4, 2, 48);
    private final BossRanges ranges = new BossRanges(96, 160, 320);
    private final EnrageRule enrage = new EnrageRule(0.5, 2,
            new BossPace(ENRAGED_ATTACK_COOLDOWN, ENRAGED_SLAM_COOLDOWN, 15, ENRAGED_LOCKOUT),
            new RoarMove("roar", 2));
    private final BossBehavior behavior = new BossBehavior(swipe, combo, slam, leap, ranges,
            new BossPace(ATTACK_COOLDOWN, SLAM_COOLDOWN, LEAP_COOLDOWN, LOCKOUT), enrage);

    /** A boss whose right edge is {@code gap} pixels left of the player, centred level with it. */
    private static Enemy bossWithGap(double gap) {
        return new Enemy("werebear", 300 - gap - 63, 95.5, 63, 57, 1, 20);
    }

    /** Plays the boss's turn until its current move ends. */
    private void finishMove(Enemy boss) {
        while (boss.isAttacking()) {
            behavior.act(boss, context);
        }
    }

    /** Pins every mob in place, so the gap stays put and there is nowhere to leap to. */
    private void pinInPlace() {
        context.space = (current, next) -> false;
    }

    @Test
    void chasesFarPlayerAndStartsTheSlamCooldownOnItsFirstTurn() {
        Enemy boss = bossWithGap(400);
        double startX = boss.getX();

        behavior.act(boss, context);

        assertEquals(startX + 1, boss.getX(), TOLERANCE);
        assertFalse(boss.isAttacking());
        assertTrue(boss.hasStartedCooldown("slam"));
        assertFalse(boss.isCooldownOver("slam"));
    }

    @Test
    void slamsOnlyOnceItsShockwaveWouldReachThePlayer() {
        pinInPlace();
        context.groundClear = false;
        Enemy boss = bossWithGap(120);
        for (int tick = 0; tick < SLAM_COOLDOWN + 5; tick++) {
            behavior.act(boss, context);
            assertFalse(boss.isAttacking());
        }

        context.groundClear = true;
        behavior.act(boss, context);

        assertEquals("slam", boss.getAttackId());
        finishMove(boss);
        assertEquals(1, context.missiles.size());
        assertFalse(boss.isCooldownOver("slam"));
    }

    @Test
    void neverSlamsPlayerWithinSwipeReach() {
        Enemy boss = bossWithGap(30);
        boss.startCooldown("slam", 0);
        boss.startAttackCooldown(100);

        behavior.act(boss, context);

        assertFalse(boss.isAttacking());
    }

    @Test
    void leapsAtFarPlayerWhenThereIsSomewhereToLand() {
        Enemy boss = bossWithGap(200);

        behavior.act(boss, context);

        assertEquals("leap", boss.getAttackId());
        assertFalse(boss.isCooldownOver("leap"));
        finishMove(boss);
        assertEquals(298, boss.getHitbox().getRight(), TOLERANCE);
    }

    @Test
    void doesNotLeapWithNowhereToLand() {
        pinInPlace();
        Enemy boss = bossWithGap(200);

        behavior.act(boss, context);

        assertFalse(boss.isAttacking());
        assertEquals(1, context.chaseSteps);
    }

    @Test
    void swipesPlayerInFrontWithinReach() {
        Enemy boss = bossWithGap(30);

        behavior.act(boss, context);
        assertEquals("swipe", boss.getAttackId());
        finishMove(boss);

        assertEquals(3, context.hits.get(0));
        assertFalse(boss.isReadyToAttack());
    }

    @Test
    void lungesAtPlayerBeyondReachButWithinComboRange() {
        Enemy boss = bossWithGap(80);

        behavior.act(boss, context);

        assertEquals("combo", boss.getAttackId());
        assertFalse(boss.isReadyToAttack());
    }

    @Test
    void squaresUpToNearbyPlayerOffToOneSide() {
        // Up and to the right, 27.5 px away: a swipe aimed at it would pass beside it.
        context.player = new Hitbox(320, 20, 48, 48);
        Enemy boss = bossWithGap(0);
        final double startX = boss.getX();
        final double startY = boss.getY();

        behavior.act(boss, context);

        assertFalse(boss.isAttacking());
        assertEquals(startX + 1, boss.getX(), TOLERANCE);
        assertEquals(startY, boss.getY(), TOLERANCE);
        assertEquals(0, context.chaseSteps);
    }

    @Test
    void chasesInsteadWhenSomethingBlocksTheSidestep() {
        // The same player off to one side, but the sidestep is blocked: rather than stand
        // still, the boss chases, which can route around the obstacle.
        context.player = new Hitbox(320, 20, 48, 48);
        Enemy boss = bossWithGap(0);
        pinInPlace();

        behavior.act(boss, context);

        assertFalse(boss.isAttacking());
        assertEquals(1, context.chaseSteps);
    }

    @Test
    void pausesAfterEveryMoveBeforeStartingAnother() {
        Enemy boss = bossWithGap(200);
        behavior.act(boss, context);
        finishMove(boss);
        // It landed beside the player, where a swipe would hit, but must wait out the lockout.
        for (int tick = 1; tick < LOCKOUT; tick++) {
            behavior.act(boss, context);
            assertFalse(boss.isAttacking());
        }

        behavior.act(boss, context);

        assertEquals("swipe", boss.getAttackId());
    }

    @Test
    void chasesWhileTheAttackCooldownRunsEvenWithThePlayerInReach() {
        Enemy boss = bossWithGap(30);
        behavior.act(boss, context);
        finishMove(boss);
        int chasesBefore = context.chaseSteps;

        behavior.act(boss, context);

        assertFalse(boss.isAttacking());
        assertEquals(chasesBefore + 1, context.chaseSteps);
    }

    @Test
    void enragesOnceAtHalfHealthWithRoar() {
        Enemy boss = bossWithGap(400);
        boss.takeDamage(10);

        behavior.act(boss, context);

        assertTrue(boss.isEnraged());
        assertEquals("roar", boss.getAttackId());
        assertEquals(2, boss.getSpeed(), TOLERANCE);
        finishMove(boss);
        behavior.act(boss, context);
        assertFalse(boss.isAttacking());
        assertEquals(2, boss.getSpeed(), TOLERANCE);
    }

    @Test
    void enragedBossUsesTheQuickerPace() {
        Enemy boss = bossWithGap(30);
        boss.takeDamage(10);
        behavior.act(boss, context);
        finishMove(boss);
        for (int tick = 0; tick < ENRAGED_LOCKOUT; tick++) {
            behavior.act(boss, context);
        }
        assertEquals("swipe", boss.getAttackId());
        finishMove(boss);

        // The enraged wait (4 ticks) and lockout (2) are short enough for another swipe two
        // turns later; the calm wait (10) would still be running.
        behavior.act(boss, context);
        behavior.act(boss, context);
        assertEquals("swipe", boss.getAttackId());
    }

    @Test
    void bossThatAppearsEnragedWaitsTheEnragedSlamCooldown() {
        pinInPlace();
        Enemy boss = bossWithGap(120);
        boss.enrage(2);

        behavior.act(boss, context);
        for (int tick = 1; tick < ENRAGED_SLAM_COOLDOWN; tick++) {
            behavior.act(boss, context);
        }
        assertFalse(boss.isAttacking());
        behavior.act(boss, context);

        assertEquals("slam", boss.getAttackId());
    }

    @Test
    void movesMustHaveDifferentNamesNotNamedLockout() {
        BossPace pace = new BossPace(1, 1, 1, 1);
        StrikeMove otherSwipe = new StrikeMove("swipe", 1, CLAW, 1, 1);
        LungeComboMove lockout = new LungeComboMove(BossBehavior.LOCKOUT, 1, CLAW, 1, 2, 3, 4,
                1);

        assertThrows(IllegalArgumentException.class,
                () -> new BossBehavior(swipe, otherSwipe, slam, leap, ranges, pace, enrage));
        assertThrows(IllegalArgumentException.class,
                () -> new BossBehavior(swipe, lockout, slam, leap, ranges, pace, enrage));
        assertThrows(NullPointerException.class,
                () -> new BossBehavior(null, combo, slam, leap, ranges, pace, enrage));
        assertThrows(NullPointerException.class,
                () -> new BossBehavior(swipe, combo, slam, leap, null, pace, enrage));
    }

    @Test
    void unknownMoveInProgressIsReported() {
        Enemy boss = bossWithGap(30);
        boss.startAttack("dance", 1, 2);

        assertThrows(IllegalStateException.class, () -> behavior.act(boss, context));
    }

    @Test
    void paceRangesAndEnrageRuleRejectBadValues() {
        BossPace pace = new BossPace(0, 1, 0, 0);
        assertEquals(0, pace.getAttackCooldownTicks());
        assertEquals(1, pace.getSlamCooldownTicks());
        assertEquals(0, pace.getLeapCooldownTicks());
        assertEquals(0, pace.getLockoutTicks());
        assertThrows(IllegalArgumentException.class, () -> new BossPace(-1, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new BossPace(1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new BossPace(1, 1, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new BossPace(1, 1, 0, -1));

        assertTrue(ranges.suitsCombo(96));
        assertFalse(ranges.suitsCombo(97));
        assertTrue(ranges.suitsLeap(160));
        assertFalse(ranges.suitsLeap(159));
        assertFalse(ranges.suitsLeap(321));
        assertThrows(IllegalArgumentException.class, () -> new BossRanges(-1, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new BossRanges(1, 3, 2));
        assertThrows(IllegalArgumentException.class, () -> new BossRanges(1, Double.NaN, 2));

        RoarMove roar = new RoarMove("roar", 1);
        assertThrows(IllegalArgumentException.class, () -> new EnrageRule(0, 1, pace, roar));
        assertThrows(IllegalArgumentException.class, () -> new EnrageRule(1.5, 1, pace, roar));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrageRule(Double.NaN, 1, pace, roar));
        assertThrows(IllegalArgumentException.class, () -> new EnrageRule(0.5, 0.9, pace, roar));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrageRule(0.5, Double.POSITIVE_INFINITY, pace, roar));
        assertThrows(NullPointerException.class, () -> new EnrageRule(0.5, 1, null, roar));
        assertThrows(NullPointerException.class, () -> new EnrageRule(0.5, 1, pace, null));
    }

    @Test
    void enrageIsDueOnlyOnceAtOrBelowTheShare() {
        Enemy boss = bossWithGap(200);
        assertFalse(enrage.isDue(boss));
        boss.takeDamage(10);
        assertTrue(enrage.isDue(boss));

        boss.enrage(enrage.getSpeedMultiplier());

        assertFalse(enrage.isDue(boss));
    }
}
