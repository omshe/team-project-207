package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Hitbox;
import entity.Player;
import entity.Shield;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks mob kinds, rosters and knockback settings, and how the interactor uses them. */
class MobKindsTest {
    private final Shield shield = new Shield();

    private final EnemyBehavior<CombatContext> idle = (enemy, context) -> enemy.standStill();
    private final EnemyKind small = new EnemyKind("small", 20, 10, 1, 1, idle);
    private final EnemyKind big = new EnemyKind("big", 50, 42, 1.2, 5, idle);
    private final Player player = new Player(456, 296, 48, 4, 10);
    private final EnemyWave wave = new EnemyWave();
    private final List<GenerateMobWavesOutputData> outputs = new ArrayList<>();

    /** Session fake with walkable ground everywhere. */
    private final class Session implements GenerateMobWavesDataAccessInterface {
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
    }

    /** A roster that alternates small and big mobs. */
    private final class AlternatingRoster implements WaveRoster {
        @Override
        public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
            List<EnemyKind> kinds = new ArrayList<>();
            for (int index = 0; index < enemyCount; index++) {
                if (index % 2 == 0) {
                    kinds.add(small);
                } else {
                    kinds.add(big);
                }
            }
            return kinds;
        }

        @Override
        public List<EnemyKind> getKinds() {
            return List.of(small, big);
        }
    }

    private GenerateMobWavesInteractor interactor(WaveRoster roster) {
        return new GenerateMobWavesInteractor(new Session(),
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
                new EdgeSpawnPositionStrategy(16), new MobWaveSettings(3, 56, 34, 2),
                roster, Knockback.none(), 960, 640);
    }

    @Test
    void wavesAreBuiltFromTheRostersKindsInOrder() {
        interactor(new AlternatingRoster()).execute(new GenerateMobWavesInputData(1, 0));

        List<Enemy> enemies = wave.getActiveEnemies();
        assertEquals(List.of("small", "big", "small"),
                List.of(enemies.get(0).getTypeId(), enemies.get(1).getTypeId(),
                        enemies.get(2).getTypeId()));
        assertEquals(50, enemies.get(1).getWidth());
        assertEquals(42, enemies.get(1).getHeight());
        assertEquals(1.2, enemies.get(1).getSpeed());
        assertEquals(5, enemies.get(1).getMaxHealth());
        assertEquals(20, enemies.get(0).getWidth());
        assertEquals("big", outputs.get(0).getEnemies().get(1).getTypeId());
    }

    @Test
    void behavioursMoveUnderTheInteractorsMovementRules() {
        EnemyKind shy = new EnemyKind("small", 20, 10, 2, 1,
                (enemy, context) -> enemy.retreatFrom(context.getPlayerHitbox(),
                        context.getMovementSpace()));
        GenerateMobWavesInteractor interactor = interactor(new SingleKindRoster(shy));
        interactor.execute(new GenerateMobWavesInputData(1, 0));
        Hitbox playerBox = new Hitbox(player.getX(), player.getY(), player.getSize(),
                player.getSize());
        List<Double> before = new ArrayList<>();
        for (Enemy enemy : wave.getActiveEnemies()) {
            before.add(enemy.getHitbox().separationFrom(playerBox));
        }

        for (int tick = 0; tick < 50; tick++) {
            interactor.execute(new GenerateMobWavesInputData(0, 0));
        }

        List<Enemy> enemies = wave.getActiveEnemies();
        for (int index = 0; index < enemies.size(); index++) {
            Hitbox box = enemies.get(index).getHitbox();
            // They backed away but the world's edge stopped them.
            assertTrue(box.separationFrom(playerBox) >= before.get(index));
            assertTrue(box.isInsideWorld(960, 640));
        }
    }

    @Test
    void chasingGoesThroughTheInjectedChaseStrategy() {
        EnemyKind chaser = new EnemyKind("small", 20, 10, 1, 1,
                (enemy, context) -> context.chasePlayer(enemy));
        List<Enemy> chased = new ArrayList<>();
        List<Hitbox> targets = new ArrayList<>();
        List<StandableArea> terrains = new ArrayList<>();
        ChaseStrategy recording = (enemy, target, space, terrain) -> {
            chased.add(enemy);
            targets.add(target);
            terrains.add(terrain);
        };
        GenerateMobWavesInteractor interactor = new GenerateMobWavesInteractor(new Session(),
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
                new EdgeSpawnPositionStrategy(16), new MobWaveSettings(3, 56, 34, 2),
                new SingleKindRoster(chaser), Knockback.none(), recording, 960, 640);

        interactor.execute(new GenerateMobWavesInputData(1, 0));

        assertEquals(wave.getActiveEnemies(), chased);
        assertEquals(player.getX(), targets.get(0).getX());
        assertEquals(player.getY(), targets.get(0).getY());
        // The map-only rule includes the world's edges.
        StandableArea terrain = terrains.get(0);
        assertTrue(terrain.isStandable(new Hitbox(10, 10, 20, 20)));
        assertFalse(terrain.isStandable(new Hitbox(950, 10, 20, 20)));
    }

    @Test
    void rejectsRostersWithTwoKindsOfTheSameType() {
        EnemyKind twin = new EnemyKind("small", 30, 30, 1, 1, idle);
        WaveRoster clash = new WaveRoster() {
            @Override
            public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
                return List.of(small);
            }

            @Override
            public List<EnemyKind> getKinds() {
                return List.of(small, twin);
            }
        };

        assertThrows(IllegalArgumentException.class, () -> interactor(clash));
    }

    @Test
    void enemyOfUnknownTypeIsWiringError() {
        // A wave holding a mob whose kind the roster does not know.
        EnemyWave haunted = new EnemyWave();
        haunted.startNextWave(List.of(new Enemy("ghost", 16, 16, 10, 10, 1, 1)));

        assertThrows(IllegalStateException.class, () -> new GenerateMobWavesInteractor(
                new GenerateMobWavesDataAccessInterface() {
                    @Override
                    public Player getPlayer() {
                        return player;
                    }

                    @Override
                    public EnemyWave getEnemyWave() {
                        return haunted;
                    }

                    @Override
                    public boolean isWalkable(Hitbox area) {
                        return true;
                    }

                    @Override
                    public Shield getShield() {
                        return shield;
                    }
                }, new GenerateMobWavesOutputBoundary() {
                    @Override
                    public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                    }

                    @Override
                    public void prepareFailView(GenerateMobWavesOutputData outputData,
                                                String message) {
                    }
                }, new EdgeSpawnPositionStrategy(16), new MobWaveSettings(3, 56, 34, 2),
                new SingleKindRoster(small), Knockback.none(), 960, 640)
                .execute(new GenerateMobWavesInputData(0, 0)));
    }

    @Test
    void singleKindRosterRepeatsItsKind() {
        SingleKindRoster roster = new SingleKindRoster(big);

        assertEquals(List.of(big, big, big), roster.chooseKinds(2, 3));
        assertEquals(List.of(big), roster.getKinds());
    }

    @Test
    void kindKeepsItsValuesAndRejectsBadOnes() {
        assertEquals("big", big.getTypeId());
        assertEquals(50, big.getWidth());
        assertEquals(42, big.getHeight());
        assertEquals(1.2, big.getSpeed());
        assertEquals(5, big.getMaxHealth());
        assertSame(idle, big.getBehavior());
        assertThrows(IllegalArgumentException.class, () -> new EnemyKind(" ", 1, 1, 1, 1, idle));
        assertThrows(IllegalArgumentException.class, () -> new EnemyKind("x", 0, 1, 1, 1, idle));
        assertThrows(IllegalArgumentException.class, () -> new EnemyKind("x", 1, 1, -1, 1, idle));
        assertThrows(IllegalArgumentException.class, () -> new EnemyKind("x", 1, 1, 1, 0, idle));
        assertThrows(NullPointerException.class, () -> new EnemyKind("x", 1, 1, 1, 1, null));
    }

    @Test
    void knockbackKeepsItsValuesAndRejectsBadOnes() {
        Knockback push = new Knockback(32, 12);

        assertEquals(32, push.getDistance());
        assertEquals(12, push.getTicks());
        assertEquals(0, Knockback.none().getDistance());
        assertEquals(0, Knockback.none().getTicks());
        assertThrows(IllegalArgumentException.class, () -> new Knockback(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Knockback(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> new Knockback(1, -1));
    }
}
