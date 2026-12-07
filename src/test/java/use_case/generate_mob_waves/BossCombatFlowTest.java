package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import entity.TestTerrain;
import entity.TileMap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks, through the interactor, what the boss's moves rely on: shockwaves that travel along
 * the ground until a wall or their range stops them, the harmless shove, the ground-path check,
 * and the lift and danger zone reported for the view.
 */
class BossCombatFlowTest {
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(30, 20);

    private final Shield shield = new Shield();

    /**
     * A wall fills x 600 to 640 from top to bottom, and one wall tile fills x 800 to 832, y 500
     * to 532; everything else is open ground.
     */
    private static final double WALL_LEFT = 600;
    private static final double WALL_RIGHT = 640;
    private static final Hitbox CORNER_TILE = new Hitbox(800, 500, 32, 32);
    private static final double TOLERANCE = 1e-9;

    private final Player player = new Player(456, 296, 48, 4, 10);
    private final EnemyWave wave = new EnemyWave();
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();
    private final List<Boolean> pathChecks = new ArrayList<>();
    /** What the test mob does on its turn; each test sets it. */
    private EnemyBehavior<BossCombatContext> action = (enemy, context) -> enemy.standStill();

    private final GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(
            new GenerateMobWavesDataAccessInterface() {
                @Override
                public Player getPlayer() {
                    return player;
                }

                @Override
                public EnemyWave getEnemyWave() {
                    return wave;
                }

                @Override
                public boolean isWalkable(Hitbox area) {
                    boolean clearOfWall = area.getRight() <= WALL_LEFT
                            || area.getX() >= WALL_RIGHT;
                    return clearOfWall && !area.overlaps(CORNER_TILE);
                }

                @Override
                public Shield getShield() {
                    return shield;
                }
            },
            new GenerateMobWavesOutputBoundary() {
                @Override
                public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                    outputs.add(outputData);
                }

                @Override
                public void prepareFailView(GenerateMobWavesOutputData outputData,
                                            String message) {
                    outputs.add(outputData);
                }
            },
            new EdgeSpawnPositionStrategy(16), new MobWaveSettings(1, 56, 34, 0),
            new SingleKindRoster(new EnemyKind("slime", 56, 34, 0, 1,
                    (enemy, context) -> action.act(enemy, context))),
            new Knockback(32, 4), 960, 640);

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(0, 0));
    }

    /** Starts a wave holding one mob at (100, 100), so the interactor gives it turns. */
    private Enemy addMob() {
        Enemy mob = new Enemy("slime", 100, 100, 56, 34, 0, 1);
        wave.startNextWave(List.of(mob));
        return mob;
    }

    private static EnemyProjectile shockwave(double left, double top, double range) {
        return new EnemyProjectile("shockwave", new Hitbox(left, top, 40, 40), 5, 0, 4, range,
                true);
    }

    @Test
    void shockwaveIsReportedWithItsTypeAndTimeInFlight() {
        wave.addEnemyProjectile(shockwave(100, 100, 320));

        tick();
        tick();

        EnemyProjectileOutputData reported = outputs.get(1).getProjectiles().get(0);
        assertEquals("shockwave", reported.getTypeId());
        assertEquals(2, reported.getTicksInFlight());
        assertEquals(130, reported.getCenterX(), TOLERANCE);
    }

    @Test
    void shockwaveStopsAtWallButArrowFliesOver() {
        // Its right edge reaches the wall (x 600) after 12 steps of 5 px.
        wave.addEnemyProjectile(shockwave(500, 100, 320));
        EnemyProjectile arrow = new EnemyProjectile(580, 50, 10, 10, 5, 0, 2);
        wave.addEnemyProjectile(arrow);

        for (int step = 0; step < 12; step++) {
            tick();
        }
        assertEquals(2, wave.getEnemyProjectiles().size());
        tick();

        assertEquals(List.of(arrow), wave.getEnemyProjectiles());
    }

    @Test
    void shockwaveCannotSlipDiagonallyThroughWallCorner() {
        // Up and to the right past the tile's top-left corner (800, 500): clear of the tile at
        // both ends of the step, but its bottom-right corner cuts 1 px into it halfway.
        wave.addEnemyProjectile(new EnemyProjectile("shockwave", new Hitbox(758, 464, 40, 40),
                4, -4, 4, 320, true));

        tick();

        assertTrue(wave.getEnemyProjectiles().isEmpty(), "the wall corner stopped it");
    }

    @Test
    void missileCannotHitBeyondItsRemainingRange() {
        // A 10 px step toward a player 8 px away, with only 3 px of range left.
        wave.addEnemyProjectile(new EnemyProjectile("arrow", new Hitbox(438, 300, 10, 10), 10,
                0, 2, 3, false));

        tick();

        assertEquals(10, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty(), "it faded out at the end of its range");
    }

    @Test
    void missileWithEnoughRangeLeftStillHits() {
        // The same shot with 9 px of range left reaches the player 8 px away.
        wave.addEnemyProjectile(new EnemyProjectile("arrow", new Hitbox(438, 300, 10, 10), 10,
                0, 2, 9, false));

        tick();

        assertEquals(8, player.getHealth());
    }

    @Test
    void shockwaveFadesOutAfterItsRange() {
        wave.addEnemyProjectile(shockwave(100, 100, 20));

        for (int step = 0; step < 3; step++) {
            tick();
        }
        assertEquals(1, wave.getEnemyProjectiles().size());
        tick();

        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void shockwaveThatReachesThePlayerHurtsIt() {
        // Ends its first step touching the player's left edge at x 456.
        wave.addEnemyProjectile(shockwave(411, 300, 320));

        tick();

        assertEquals(6, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void raisedShieldFacingTheShockwaveTakesItWithoutTheHurtFlash() {
        // Step left to face the wave; the player's left edge is now at x 452.
        player.move(-1, 0, OPEN_GROUND);
        shield.update(true);
        wave.addEnemyProjectile(shockwave(411, 300, 320));

        tick();

        assertEquals(10, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertFalse(shield.isRaised(), "the shield broke taking the slam");
        assertTrue(player.isStunned());
        assertFalse(player.isHurt());
    }

    @Test
    void shockwaveFromBehindHitsThroughTheRaisedShield() {
        // A new player faces right, away from this wave.
        shield.update(true);
        wave.addEnemyProjectile(shockwave(411, 300, 320));

        tick();

        assertEquals(6, player.getHealth());
        assertTrue(shield.isRaised());
    }

    @Test
    void shockwaveCannotHitThePlayerThroughWalls() {
        // A fast wave right of the wall whose step would reach the player (right edge x 504)
        // only by crossing the wall at x 600 to 640.
        wave.addEnemyProjectile(new EnemyProjectile("shockwave", new Hitbox(650, 300, 40, 40),
                -200, 0, 4, 1000, true));

        tick();

        assertEquals(10, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void arrowStillHitsThePlayerOverWalls() {
        wave.addEnemyProjectile(new EnemyProjectile(650, 300, 10, 10, -200, 0, 2));

        tick();

        assertEquals(8, player.getHealth());
    }

    @Test
    void mobsKeepOffTheSpotThatLeapingMobClaimed() {
        Enemy walker = new Enemy("slime", 100, 100, 56, 34, 2, 1);
        Enemy leaper = new Enemy("slime", 100, 400, 56, 34, 0, 1);
        leaper.reserveSpot(new Hitbox(300, 100, 56, 34));
        wave.startNextWave(List.of(walker, leaper));
        action = (enemy, context) -> {
            if (enemy == walker) {
                enemy.moveToward(300, 100, context.getMovementSpace());
            }
        };

        for (int step = 0; step < 150; step++) {
            tick();
        }

        assertTrue(walker.getX() > 150, "the walker did head for the spot");
        assertTrue(walker.getHitbox().getRight() <= 300 + Hitbox.CONTACT_TOLERANCE,
                "but stopped short of the claimed spot");
    }

    @Test
    void groundSpaceIgnoresOtherMobsButNotWalls() {
        List<Boolean> allowed = new ArrayList<>();
        Enemy neighbour = new Enemy("slime", 300, 100, 56, 34, 0, 1);
        wave.startNextWave(List.of(new Enemy("slime", 200, 100, 56, 34, 0, 1), neighbour));
        action = (enemy, context) -> {
            if (enemy != neighbour) {
                Hitbox ontoNeighbour = new Hitbox(290, 100, 56, 34);
                allowed.add(context.getMovementSpace().canOccupy(enemy.getHitbox(),
                        ontoNeighbour));
                allowed.add(context.getGroundSpace().canOccupy(enemy.getHitbox(),
                        ontoNeighbour));
                allowed.add(context.getGroundSpace().canOccupy(enemy.getHitbox(),
                        new Hitbox(580, 100, 56, 34)));
            }
        };

        tick();

        assertEquals(List.of(false, true, false), allowed);
    }

    @Test
    void shovePushesThePlayerAwayWithoutHurtingIt() {
        addMob();
        action = (enemy, context) -> context.shovePlayer(enemy.getHitbox());
        final double startX = player.getX();

        tick();
        player.move(0, 0, OPEN_GROUND);

        assertEquals(10, player.getHealth());
        assertTrue(player.getX() > startX, "pushed away from the mob on its left");
    }

    @Test
    void shoveRightAfterLandedBlowKeepsTheHurtKnockback() {
        // The mob, on the player's left, claws it and then shoves it in the same turn.
        addMob();
        action = (enemy, context) -> {
            context.hitPlayer(1, enemy.getHitbox());
            context.shovePlayer(enemy.getHitbox());
        };

        tick();

        assertEquals(9, player.getHealth());
        assertTrue(player.isHurt(), "the shove did not end the hurt flash");
    }

    @Test
    void shoveAfterShieldBlockStillPushes() {
        // A blocked blow pushes without hurting, so the shove that follows still applies. The
        // player faces left, toward the mob.
        player.move(-1, 0, OPEN_GROUND);
        shield.update(true);
        addMob();
        action = (enemy, context) -> {
            context.hitPlayer(1, enemy.getHitbox());
            context.shovePlayer(enemy.getHitbox());
        };

        tick();

        assertEquals(10, player.getHealth());
        assertTrue(player.isStunned());
        assertFalse(player.isHurt());
    }

    @Test
    void shoveAfterBlowThatDefeatsThePlayerPushesNothing() {
        // The mob's claw takes the player's last health, then its body shoves: a defeated
        // player is not pushed at all.
        addMob();
        action = (enemy, context) -> {
            context.hitPlayer(10, enemy.getHitbox());
            context.shovePlayer(enemy.getHitbox());
        };

        tick();

        assertEquals(0, player.getHealth());
        assertFalse(player.isStunned());
    }

    @Test
    void groundPathReachesSmallTargetOnlyOnItsLastStep() {
        // Tiny boxes 100 px apart: they only touch once the slide reaches the target itself.
        addMob();
        action = (enemy, context) -> pathChecks.add(context.hasGroundPath(
                new Hitbox(100, 300, 2, 2), new Hitbox(200, 300, 2, 2)));

        tick();

        assertEquals(List.of(true), pathChecks);
    }

    @Test
    void groundPathIsClearOnlyIfNoWallIsInTheWay() {
        addMob();
        action = (enemy, context) -> {
            Hitbox start = new Hitbox(100, 300, 40, 40);
            pathChecks.add(context.hasGroundPath(start, context.getPlayerHitbox()));
            pathChecks.add(context.hasGroundPath(start, new Hitbox(800, 300, 48, 48)));
        };

        tick();

        assertEquals(List.of(true, false), pathChecks);
    }

    @Test
    void liftAndDangerZoneAreReportedForTheView() {
        final Enemy mob = addMob();
        action = (enemy, context) -> {
            enemy.setLift(12);
            enemy.markDangerZone(new Hitbox(80, 90, 30, 20));
        };

        tick();

        EnemyOutputData reported = outputs.get(0).getEnemies().get(0);
        assertEquals(12, reported.getLift(), TOLERANCE);
        assertTrue(reported.hasDangerZone());
        assertEquals(80, reported.getDangerZone().getLeft(), TOLERANCE);
        assertEquals(90, reported.getDangerZone().getTop(), TOLERANCE);
        assertEquals(30, reported.getDangerZone().getWidth(), TOLERANCE);
        assertEquals(20, reported.getDangerZone().getHeight(), TOLERANCE);

        mob.clearDangerZone();
        action = (enemy, context) -> enemy.standStill();
        tick();
        assertFalse(outputs.get(1).getEnemies().get(0).hasDangerZone());
    }
}
