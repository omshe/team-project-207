package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** Checks how the interactor flies mob missiles: they move, hit the player, or leave the world. */
class MobMissileTest {
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(30, 20);

    private final Shield shield = new Shield();

    private final Player player = new Player(456, 296, 48, 4, 10);
    private final EnemyWave wave = new EnemyWave();
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();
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
                    return true;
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
                    (enemy, context) -> enemy.standStill())),
            new Knockback(32, 4), 960, 640);

    private void tick() {
        interactor.execute(new GenerateMobWavesInputData(0, 0));
    }

    @Test
    void missileMovesEveryTickAndIsReported() {
        EnemyProjectile arrow = new EnemyProjectile(100, 100, 10, 10, 5, 0, 2);
        wave.addEnemyProjectile(arrow);

        tick();
        tick();

        assertEquals(110, arrow.getHitbox().getX(), 1e-9);
        EnemyProjectileOutputData reported = outputs.get(1).getProjectiles().get(0);
        assertEquals(115, reported.getCenterX(), 1e-9);
        assertEquals(105, reported.getCenterY(), 1e-9);
        assertEquals(5, reported.getVelocityX());
        assertEquals(0, reported.getVelocityY());
    }

    @Test
    void missileThatReachesThePlayerHurtsAndPushesItThenDisappears() {
        // Ends its first step touching the player's left edge at x 456.
        wave.addEnemyProjectile(new EnemyProjectile(441, 315, 10, 10, 5, 0, 2));

        tick();

        assertEquals(8, player.getHealth());
        assertTrue(player.isStunned());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        player.move(0, 0, OPEN_GROUND);
        assertTrue(player.getX() > 456, "pushed along the arrow's flight");
    }

    // ----- Use Case 11: a raised shield absorbs the missiles it faces -----

    /** An arrow that touches the player's right edge (x 504) in its first step, flying left. */
    private void arrowFromTheRight(double top) {
        wave.addEnemyProjectile(new EnemyProjectile(509, top, 10, 10, -5, 0, 2));
    }

    /** An arrow that touches the player's left edge (x 456) in its first step, flying right. */
    private void arrowFromTheLeft(double top) {
        wave.addEnemyProjectile(new EnemyProjectile(441, top, 10, 10, 5, 0, 2));
    }

    @Test
    void raisedShieldAbsorbsTheMissileItFacesAndBreaks() {
        // A new player faces right, toward this arrow.
        shield.update(true);
        arrowFromTheRight(315);

        tick();

        assertEquals(10, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        // Like any blow, an absorbed missile still pushes the player along its flight.
        assertTrue(player.isStunned());
        assertFalse(player.isHurt(), "an absorbed missile does not make the player flinch");
        player.move(0, 0, OPEN_GROUND);
        assertTrue(player.getX() < 456, "pushed left, away from the arrow");
        assertFalse(shield.isRaised());
        assertEquals(Shield.STANDARD_BREAK_TICKS, shield.getBrokenTicksLeft());
    }

    @Test
    void raisedShieldDoesNotStopMissileFromBehind() {
        shield.update(true);
        arrowFromTheLeft(315);

        tick();

        assertEquals(8, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertTrue(shield.isRaised(), "the shield was not hit, so it stays up");
    }

    @Test
    void turningToFaceTheMissileLetsTheShieldAbsorbIt() {
        // Step left: the player now faces left, and its left edge is at x 452.
        player.move(-1, 0, OPEN_GROUND);
        shield.update(true);
        arrowFromTheLeft(315);

        tick();

        assertEquals(10, player.getHealth());
        assertFalse(shield.isRaised());
    }

    @Test
    void shieldAbsorbsOneOfTwoMissilesArrivingTogetherAndTheOtherHits() {
        shield.update(true);
        arrowFromTheRight(315);
        arrowFromTheRight(300);

        tick();

        assertEquals(8, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void loweredShieldLetsTheMissileHit() {
        shield.update(false);
        arrowFromTheRight(315);

        tick();

        assertEquals(8, player.getHealth());
        assertEquals(0, shield.getBrokenTicksLeft());
    }

    @Test
    void secondArrowInTheSameTickIgnoresAnAlreadyDefeatedPlayer() {
        player.takeDamage(8);
        // Both end their first step touching the player's left edge.
        wave.addEnemyProjectile(new EnemyProjectile(441, 315, 10, 10, 5, 0, 2));
        wave.addEnemyProjectile(new EnemyProjectile(441, 300, 10, 10, 5, 0, 2));

        tick();

        assertEquals(0, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void diagonalMissileClippingPlayerCornerStillHits() {
        // Both ends of the step miss the player's bottom-left corner; the path between does not.
        wave.addEnemyProjectile(new EnemyProjectile(444, 341.5, 10, 10, 3.5355, 3.5355, 2));

        tick();

        assertEquals(8, player.getHealth());
        assertTrue(wave.getEnemyProjectiles().isEmpty());
    }

    @Test
    void fastMissileThatPassesThroughThePlayerStillPushesItAwayFromTheShot() {
        // From the left at 100 px per tick: the step ends right of the player's centre.
        wave.addEnemyProjectile(new EnemyProjectile(436, 315, 10, 10, 100, 0, 2));
        final double startX = player.getX();

        tick();
        player.move(0, 0, OPEN_GROUND);

        assertEquals(8, player.getHealth());
        assertTrue(player.getX() > startX, "pushed right, away from the shot");
    }

    @Test
    void missileThatLeavesTheWorldDisappears() {
        wave.addEnemyProjectile(new EnemyProjectile(948, 10, 10, 10, 5, 0, 2));

        tick();

        assertTrue(wave.getEnemyProjectiles().isEmpty());
        assertEquals(10, player.getHealth());
    }

    @Test
    void missilesFreezeOnceThePlayerIsDefeated() {
        EnemyProjectile arrow = new EnemyProjectile(100, 100, 10, 10, 5, 0, 2);
        wave.addEnemyProjectile(arrow);
        player.takeDamage(10);

        tick();

        assertEquals(100, arrow.getHitbox().getX());
        assertEquals(1, outputs.get(0).getProjectiles().size());
    }

    @Test
    void firedMissilesJoinTheWaveAndStartMovingNextTick() {
        GenerateMobWavesInteractor shooter = new GenerateMobWavesInteractor(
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
                        return true;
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
                        (enemy, context) -> context.fireProjectile(
                                new EnemyProjectile(50, 50, 10, 10, 1, 0, 1)))),
                Knockback.none(), 960, 640);

        shooter.execute(new GenerateMobWavesInputData(1, 0));

        assertEquals(1, wave.getEnemyProjectiles().size());
        assertEquals(50, wave.getEnemyProjectiles().get(0).getHitbox().getX());
    }
}
