package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Checks the boss's ranged moves: the slam that sends a shockwave along the ground, and the
 * leap that lands beside where the player was.
 */
class SlamAndLeapTest {
    private static final double TOLERANCE = 1e-9;
    private final RecordingCombatContext context =
            new RecordingCombatContext(new Hitbox(300, 100, 48, 48));
    private final GroundWave wave = new GroundWave("shockwave", 40, 5, 320, 4);
    private final SlamWaveMove slam = new SlamWaveMove("slam", 2, 3, wave);
    // Crouch for 2 ticks, fly for 4 (landing on tick 6), recover for 2.
    private final LeapMove leap = new LeapMove("leap", 2, 16, 2, 4, 2, 48);

    /** A boss whose right edge is {@code gap} pixels left of the player, centred level with it. */
    private static Enemy bossWithGap(double gap) {
        return new Enemy("werebear", 300 - gap - 63, 95.5, 63, 57, 1, 25);
    }

    private void playOut(TimedMove move, Enemy boss) {
        while (boss.isAttacking()) {
            move.continueMove(boss, context);
        }
    }

    @Test
    void slamSendsShockwaveAtThePlayerOnItsStrikeTick() {
        Enemy boss = bossWithGap(100);

        slam.start(boss, context);
        slam.continueMove(boss, context);
        assertTrue(context.missiles.isEmpty());
        slam.continueMove(boss, context);

        assertEquals(1, context.missiles.size());
        EnemyProjectile shockwave = context.missiles.get(0);
        assertEquals("shockwave", shockwave.getTypeId());
        assertEquals(5, shockwave.getVelocityX(), TOLERANCE);
        assertEquals(0, shockwave.getVelocityY(), TOLERANCE);
        assertEquals(4, shockwave.getDamage());
        assertTrue(shockwave.isGroundBound());
        assertEquals(boss.getHitbox().getCenterX(), shockwave.getHitbox().getCenterX(),
                TOLERANCE);
        assertTrue(context.hits.isEmpty());
        assertFalse(boss.isMoving());
    }

    @Test
    void slamOnlyHasClearShotWithinRangeAlongClearGround() {
        assertTrue(slam.hasClearShot(bossWithGap(100), context));
        // Centres 455 px apart: beyond the wave's 320 px range.
        assertFalse(slam.hasClearShot(bossWithGap(400), context));

        context.groundClear = false;
        assertFalse(slam.hasClearShot(bossWithGap(100), context));
    }

    @Test
    void waveHeadsRightWhenSourceAndTargetShareCentre() {
        Hitbox same = new Hitbox(0, 0, 40, 40);

        EnemyProjectile shockwave = wave.launch(same, same);

        assertEquals(5, shockwave.getVelocityX(), TOLERANCE);
        assertEquals(0, shockwave.getVelocityY(), TOLERANCE);
    }

    @Test
    void slamAndWaveRejectBadValues() {
        assertThrows(NullPointerException.class, () -> new SlamWaveMove(null, 1, 1, wave));
        assertThrows(NullPointerException.class, () -> new SlamWaveMove("s", 1, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new SlamWaveMove(" ", 1, 1, wave));
        assertThrows(IllegalArgumentException.class, () -> new SlamWaveMove("s", 0, 1, wave));
        assertThrows(IllegalArgumentException.class, () -> new SlamWaveMove("s", 2, 1, wave));
        assertThrows(NullPointerException.class, () -> new GroundWave(null, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GroundWave("", 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GroundWave("w", 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GroundWave("w", 1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new GroundWave("w", 1, 1, Double.POSITIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> new GroundWave("w", 1, 1, 1, -1));
    }

    @Test
    void leapLandsJustShortOfThePlayerOnTheLineToIt() {
        Optional<Hitbox> landing = leap.findLanding(bossWithGap(200), context);

        assertTrue(landing.isPresent());
        assertEquals(298, landing.get().getRight(), TOLERANCE);
        assertEquals(95.5, landing.get().getY(), TOLERANCE);
    }

    @Test
    void leapTriesFurtherBackWhenTheNearestSpotIsTaken() {
        context.space = (current, next) -> next.getRight() <= 290;

        Optional<Hitbox> landing = leap.findLanding(bossWithGap(200), context);

        assertEquals(290, landing.get().getRight(), TOLERANCE);
    }

    @Test
    void leapClaimsItsLandingSpotUntilTouchdown() {
        Enemy boss = bossWithGap(200);
        Hitbox landing = leap.findLanding(boss, context).orElseThrow();

        leap.start(boss, context);

        assertEquals(landing.getX(), boss.getReservedSpot().orElseThrow().getX(), TOLERANCE);
        assertEquals(landing.getY(), boss.getReservedSpot().orElseThrow().getY(), TOLERANCE);
        playOut(leap, boss);
        assertTrue(boss.getReservedSpot().isEmpty());
    }

    @Test
    void defeatMidLeapDropsTheClaimedSpot() {
        Enemy boss = bossWithGap(200);
        leap.start(boss, context);

        boss.defeat();

        assertTrue(boss.getReservedSpot().isEmpty());
        assertThrows(NullPointerException.class, () -> boss.reserveSpot(null));
    }

    @Test
    void leapHasNoLandingWhenNoSpotIsFree() {
        context.space = (current, next) -> false;

        assertTrue(leap.findLanding(bossWithGap(200), context).isEmpty());
    }

    @Test
    void leapCrouchesFliesInAnArcAndLandsOnThePlayer() {
        Enemy boss = bossWithGap(200);
        final double startX = boss.getX();
        leap.start(boss, context);
        Hitbox zone = boss.getDangerZone().get();
        assertEquals(298 + 16, zone.getRight(), TOLERANCE);

        leap.continueMove(boss, context);
        leap.continueMove(boss, context);
        assertEquals(startX, boss.getX(), TOLERANCE);
        assertFalse(boss.isAirborne());

        leap.continueMove(boss, context);
        assertEquals(36, boss.getLift(), TOLERANCE);
        leap.continueMove(boss, context);
        assertEquals(48, boss.getLift(), TOLERANCE);
        leap.continueMove(boss, context);
        assertTrue(context.hits.isEmpty());
        leap.continueMove(boss, context);

        assertEquals(298, boss.getHitbox().getRight(), TOLERANCE);
        assertFalse(boss.isAirborne());
        assertFalse(boss.getDangerZone().isPresent());
        assertEquals(List.of(2), context.hits);
        playOut(leap, boss);
        assertEquals("leap", leap.getName());
    }

    @Test
    void leapFliesOverAnythingInTheWay() {
        Enemy boss = bossWithGap(200);
        leap.start(boss, context);
        context.space = (current, next) -> false;

        playOut(leap, boss);

        assertEquals(298, boss.getHitbox().getRight(), TOLERANCE);
    }

    @Test
    void playerWhoLeavesTheMarkedSpotIsNotHit() {
        Enemy boss = bossWithGap(200);
        leap.start(boss, context);
        context.player = new Hitbox(300, 200, 48, 48);

        playOut(leap, boss);

        assertTrue(context.hits.isEmpty());
    }

    @Test
    void leapWithNowhereToLandHopsInPlace() {
        Enemy boss = bossWithGap(200);
        final double startX = boss.getX();
        context.space = (current, next) -> false;

        leap.start(boss, context);
        playOut(leap, boss);

        assertEquals(startX, boss.getX(), TOLERANCE);
        assertTrue(context.hits.isEmpty());
    }

    @Test
    void leapRejectsBadValues() {
        assertThrows(NullPointerException.class, () -> new LeapMove(null, 1, 1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("", 1, 1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("l", -1, 1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("l", 1, -1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("l", 1, 1, 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("l", 1, 1, 1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LeapMove("l", 1, 1, 1, 1, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new LeapMove("l", 1, 1, 1, 1, 1, Double.NaN));
    }
}
