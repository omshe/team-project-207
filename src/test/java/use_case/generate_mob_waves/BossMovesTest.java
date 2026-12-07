package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.Hitbox;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks the boss's close-range moves: the aimed swipe, the lunging combo whose dash commits to
 * where the player was, and the roar; and where the leap can land.
 */
class BossMovesTest {
    private static final double TOLERANCE = 1e-9;
    private static final StrikeZone CLAW = new StrikeZone(40, 28);
    private final RecordingCombatContext context =
            new RecordingCombatContext(new Hitbox(300, 100, 48, 48));

    /** A boss whose right edge is {@code gap} pixels left of the player, centred level with it. */
    private static Enemy bossWithGap(double gap) {
        return new Enemy("werebear", 300 - gap - 63, 95.5, 63, 57, 1, 25);
    }

    /** Plays the move until it ends. */
    private void playOut(TimedMove move, Enemy boss) {
        while (boss.isAttacking()) {
            move.continueMove(boss, context);
        }
    }

    @Test
    void swipeMarksItsZoneThenLandsOnPlayerWhoStaysInIt() {
        StrikeMove swipe = new StrikeMove("swipe", 3, CLAW, 2, 3);
        Enemy boss = bossWithGap(30);

        swipe.start(boss, context);
        assertEquals("swipe", boss.getAttackId());
        assertTrue(boss.getDangerZone().isPresent());
        swipe.continueMove(boss, context);
        assertTrue(context.hits.isEmpty());
        swipe.continueMove(boss, context);

        assertEquals(List.of(3), context.hits);
        assertFalse(boss.getDangerZone().isPresent());
        assertFalse(boss.isMoving());
    }

    @Test
    void swipeMissesPlayerWhoStepsSidewaysOutOfTheStrip() {
        StrikeMove swipe = new StrikeMove("swipe", 3, CLAW, 2, 3);
        Enemy boss = bossWithGap(20);
        swipe.start(boss, context);

        // Still within reach, but 40 px up: clear of the 28 px strip aimed at its old centre.
        context.player = new Hitbox(300, 60, 48, 48);
        playOut(swipe, boss);

        assertTrue(context.hits.isEmpty());
    }

    @Test
    void swipeMissesPlayerWhoGetsBehindTheBoss() {
        StrikeMove swipe = new StrikeMove("swipe", 3, CLAW, 2, 3);
        Enemy boss = bossWithGap(20);
        swipe.start(boss, context);

        context.player = new Hitbox(boss.getX() - 50, 100, 48, 48);
        playOut(swipe, boss);

        assertTrue(context.hits.isEmpty());
    }

    @Test
    void swipeTurnsToThePlayerAndKnowsWhenItWouldHit() {
        StrikeMove swipe = new StrikeMove("swipe", 3, CLAW, 2, 3);
        Enemy boss = new Enemy("werebear", 400, 95.5, 63, 57, 1, 25);

        assertFalse(swipe.wouldHit(boss, context.player));
        swipe.start(boss, context);

        assertTrue(boss.isFacingLeft());
        assertTrue(swipe.wouldHit(bossWithGap(40), context.player));
        assertFalse(swipe.wouldHit(bossWithGap(41), context.player));
        assertEquals(40, swipe.getReach(), TOLERANCE);
    }

    @Test
    void swipeRejectsBadValues() {
        assertThrows(NullPointerException.class, () -> new StrikeMove(null, 1, CLAW, 1, 1));
        assertThrows(NullPointerException.class, () -> new StrikeMove("s", 1, null, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StrikeMove(" ", 1, CLAW, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StrikeMove("s", -1, CLAW, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StrikeMove("s", 1, CLAW, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new StrikeMove("s", 1, CLAW, 2, 1));
    }

    @Test
    void comboStrikesThenDashesStraightAndStrikesAgain() {
        // First blow on tick 1, dash on ticks 2-3 at 2 steps per tick, second blow on tick 4.
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
        Enemy boss = bossWithGap(30);
        final double startX = boss.getX();

        combo.start(boss, context);
        combo.continueMove(boss, context);
        assertEquals(List.of(2), context.hits);
        assertEquals(startX, boss.getX(), TOLERANCE);

        combo.continueMove(boss, context);
        combo.continueMove(boss, context);
        assertEquals(startX + 4, boss.getX(), TOLERANCE);
        assertTrue(boss.getDangerZone().isPresent());

        combo.continueMove(boss, context);
        assertEquals(List.of(2, 2), context.hits);
        combo.continueMove(boss, context);
        assertFalse(boss.isAttacking());
        // The dash is a straight line, not a chase.
        assertEquals(0, context.chaseSteps);
    }

    @Test
    void comboDashKeepsToWhereThePlayerWasSoSidestepDodgesIt() {
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
        Enemy boss = bossWithGap(30);
        final double startY = boss.getY();
        combo.start(boss, context);
        combo.continueMove(boss, context);

        // After the first blow, the player steps 60 px down; the dash does not follow.
        context.player = new Hitbox(300, 160, 48, 48);
        playOut(combo, boss);

        assertEquals(startY, boss.getY(), TOLERANCE);
        assertEquals(List.of(2), context.hits);
    }

    @Test
    void comboDashStopsOnTouchingThePlayer() {
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
        Enemy boss = bossWithGap(3);
        final double startX = boss.getX();

        combo.start(boss, context);
        playOut(combo, boss);

        assertEquals(startX + 3, boss.getX(), TOLERANCE);
    }

    @Test
    void comboDashSlidesAlongWallInItsWay() {
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
        // Up and to the left of the player, so the dash heads down-right.
        Enemy boss = new Enemy("werebear", 150, 20, 63, 57, 1, 25);
        final double startX = boss.getX();
        final double startY = boss.getY();
        // A wall the boss cannot go below: the diagonal is blocked, a sideways slide is not.
        context.groundSpace = (current, next) -> next.getY() <= current.getY();

        combo.start(boss, context);
        playOut(combo, boss);

        assertTrue(boss.getX() > startX, "slid right along the wall");
        assertEquals(startY, boss.getY(), TOLERANCE);
    }

    @Test
    void comboDashBargesThroughOtherMobs() {
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 2);
        Enemy boss = bossWithGap(30);
        final double startX = boss.getX();
        // Mobs crowd every step, but the ground is open.
        context.space = (current, next) -> false;

        combo.start(boss, context);
        playOut(combo, boss);

        assertEquals(startX + 4, boss.getX(), TOLERANCE);
    }

    @Test
    void comboBlowsCanEachBeDodged() {
        LungeComboMove combo = new LungeComboMove("combo", 2, CLAW, 1, 2, 4, 5, 1);
        Enemy boss = bossWithGap(30);
        combo.start(boss, context);
        context.player = new Hitbox(900, 100, 48, 48);

        playOut(combo, boss);

        assertTrue(context.hits.isEmpty());
        assertEquals("combo", combo.getName());
    }

    @Test
    void comboRejectsBadValuesAndTicksOutOfOrder() {
        assertThrows(NullPointerException.class,
                () -> new LungeComboMove(null, 1, CLAW, 1, 2, 3, 4, 1));
        assertThrows(NullPointerException.class,
                () -> new LungeComboMove("c", 1, null, 1, 2, 3, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("", 1, CLAW, 1, 2, 3, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", -1, CLAW, 1, 2, 3, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", 1, CLAW, 1, 2, 3, 4, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", 1, CLAW, 0, 2, 3, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", 1, CLAW, 2, 1, 3, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", 1, CLAW, 1, 2, 2, 4, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LungeComboMove("c", 1, CLAW, 1, 2, 3, 3, 1));
    }

    @Test
    void roarStandsStillForItsWholeLengthAndHitsNothing() {
        RoarMove roar = new RoarMove("roar", 3);
        Enemy boss = bossWithGap(0);

        roar.start(boss, context);
        assertEquals("roar", boss.getAttackId());
        roar.continueMove(boss, context);
        roar.continueMove(boss, context);
        assertTrue(boss.isAttacking());
        roar.continueMove(boss, context);

        assertFalse(boss.isAttacking());
        assertTrue(context.hits.isEmpty());
        assertEquals("roar", roar.getName());
    }

    @Test
    void leapFindsNoLandingWhenTheBossIsCentredOnThePlayer() {
        // With no direction from the boss to the player, there is no side to land on.
        LeapMove leap = new LeapMove("leap", 2, 16, 2, 4, 2, 48);
        Enemy boss = new Enemy("werebear", 300 - 7.5, 100 - 4.5, 63, 57, 1, 25);

        assertTrue(leap.findLanding(boss, context).isEmpty());
    }

    @Test
    void roarRejectsBadValues() {
        assertThrows(NullPointerException.class, () -> new RoarMove(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new RoarMove(" ", 1));
        assertThrows(IllegalArgumentException.class, () -> new RoarMove("roar", 0));
    }
}
