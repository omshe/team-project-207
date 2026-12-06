package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChainLightningSettings;
import entity.ChainLightningSpell;
import entity.Enemy;
import entity.Hitbox;
import entity.Player;
import entity.TestTerrain;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises instant targeting, rejection and numeric damage without graphics. */
class ChainLightningCastInteractorTest {
    private final Player player = new Player(-5, -5, 10, 4);
    private final List<Enemy> enemies = new ArrayList<>();
    private final RecordingOutput output = new RecordingOutput();
    private final EnemyTargetingDataAccessInterface data = new EnemyTargetingDataAccessInterface() {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public List<Enemy> getEnemies() {
            return List.copyOf(enemies);
        }
    };
    /** A wall along the vertical line x = wallX, as tall as the arena; NaN means no wall. */
    private double wallX = Double.NaN;
    private final LineOfSightDataAccessInterface sight = (fromX, fromY, toX, toY) ->
            !(Math.min(fromX, toX) < wallX && wallX < Math.max(fromX, toX));

    @Test
    void resolvesFourHitsBeforeOneResultAndLeavesFifthUnchanged() {
        for (int i = 0; i < 5; i++) {
            enemies.add(enemy(100 + i * 70, 0));
        }
        cast(100, 0);
        assertEquals(1, output.successes);
        assertEquals(0, output.failures);
        for (int i = 0; i < 5; i++) {
            assertEquals(i < 4 ? 9 : 10, enemies.get(i).getHealth());
        }
        assertEquals(5, output.result.getPaths().get(0).getPoints().size());
        assertEquals(0, output.result.getPaths().get(0).getPoints().get(0).getX());
        assertEquals(310, output.result.getPaths().get(0).getPoints().get(4).getX());
    }

    @Test
    void choosesNearestAimThenNearestUnvisitedWithStableTies() {
        Enemy first = enemy(100, 0);
        Enemy tieWinner = enemy(110, 10);
        Enemy tieLoser = enemy(110, -10);
        enemies.addAll(List.of(tieWinner, tieLoser, first, first));
        cast(100, 0);
        List<SpellPathOutputData.Point> points = output.result.getPaths().get(0).getPoints();
        assertEquals(4, points.size());
        assertEquals(100, points.get(1).getX());
        assertEquals(10, points.get(2).getY());
        assertEquals(-10, points.get(3).getY());
        assertEquals(9, first.getHealth());
    }

    @Test
    void distinctOverlappingEnemiesAreBothEligibleButNeverRevisited() {
        enemies.addAll(List.of(enemy(0, 0), enemy(0, 0)));
        cast(0, 0);
        assertEquals(3, output.result.getPaths().get(0).getPoints().size());
        assertEquals(9, enemies.get(0).getHealth());
        assertEquals(9, enemies.get(1).getHealth());
    }

    @Test
    void includesExactReachToleranceAndJumpBoundaries() {
        enemies.addAll(List.of(enemy(320, 0), enemy(512, 0), enemy(705, 0)));
        cast(256, 0);
        assertEquals(9, enemies.get(0).getHealth());
        assertEquals(9, enemies.get(1).getHealth());
        assertEquals(10, enemies.get(2).getHealth());
    }

    @Test
    void initialTieUsesRosterOrderAndHonoursAnInjectedSingleTargetCap() {
        enemies.addAll(List.of(enemy(120, 0), enemy(100, 0)));
        new ChainLightningCastInteractor(data, sight, output, new ChainLightningSpell(),
                new ChainLightningSettings(1, 320, 64, 192, 1))
                .execute(new CastSpellInputData("chain_lightning", 110, 0));
        assertEquals(9, enemies.get(0).getHealth());
        assertEquals(10, enemies.get(1).getHealth());
        assertEquals(2, output.result.getPaths().get(0).getPoints().size());
    }

    @Test
    void capturedPathNeverTracksLaterPlayerOrEnemyMotion() {
        Enemy moving = new Enemy(95, -5, 10, 10, 4, 10);
        enemies.add(moving);
        cast(100, 0);
        moving.pursue(new Hitbox(player.getX(), player.getY(),
                player.getSize(), player.getSize()));
        player.move(1, 0, TestTerrain.openGround(30, 20));
        List<SpellPathOutputData.Point> points = output.result.getPaths().get(0).getPoints();
        assertEquals(0, points.get(0).getX());
        assertEquals(100, points.get(1).getX());
        assertTrue(moving.getHitbox().getCenterX() < points.get(1).getX());
    }

    @Test
    void missingFirstTargetRejectsWithoutAnyMutationOrEvent() {
        enemies.add(enemy(321, 0));
        cast(321, 0);
        enemies.clear();
        enemies.add(enemy(100, 0));
        cast(35, 0);
        assertEquals(2, output.failures);
        assertEquals(0, output.successes);
        assertEquals(10, enemies.get(0).getHealth());
    }

    @Test
    void skipsDefeatedEnemiesAndAcceptsShortChain() {
        Enemy defeated = enemy(100, 0);
        defeated.takeDamage(10);
        enemies.addAll(List.of(defeated, enemy(110, 0), enemy(500, 0)));
        cast(100, 0);
        assertEquals(1, output.successes);
        assertEquals(2, output.result.getPaths().get(0).getPoints().size());
        assertEquals(9, enemies.get(1).getHealth());
        assertEquals(10, enemies.get(2).getHealth());
    }

    // ----- Walls block lightning -----

    @Test
    void enemyBehindWallCannotBeStruckAndPlayerIsToldWhy() {
        enemies.add(enemy(100, 0));
        wallX = 50;
        cast(100, 0);
        assertEquals(0, output.successes);
        assertEquals(1, output.failures);
        assertEquals("Walls or water block the lightning.", output.failure);
        assertEquals(10, enemies.get(0).getHealth());
    }

    @Test
    void visibleEnemyNearTheAimIsStruckInsteadOfHiddenOne() {
        Enemy hidden = enemy(100, 0);
        Enemy visible = enemy(40, 0);
        enemies.addAll(List.of(hidden, visible));
        wallX = 60;
        cast(70, 0);
        assertEquals(1, output.successes);
        assertEquals(10, hidden.getHealth());
        assertEquals(9, visible.getHealth());
    }

    @Test
    void chainSkipsEnemyBehindWallAndJumpsToNextOneInSight() {
        Enemy first = enemy(100, 0);
        Enemy behindWall = enemy(170, 0);
        Enemy inSight = enemy(100, 100);
        enemies.addAll(List.of(first, behindWall, inSight));
        wallX = 140;
        cast(100, 0);
        assertEquals(9, first.getHealth());
        assertEquals(10, behindWall.getHealth());
        assertEquals(9, inSight.getHealth());
        assertEquals(3, output.result.getPaths().get(0).getPoints().size());
    }

    @Test
    void chainEndsWhenEveryNextEnemyIsBehindWall() {
        enemies.addAll(List.of(enemy(100, 0), enemy(170, 0)));
        wallX = 140;
        cast(100, 0);
        assertEquals(1, output.successes);
        assertEquals(2, output.result.getPaths().get(0).getPoints().size());
        assertEquals(10, enemies.get(1).getHealth());
    }

    @Test
    void rejectsWrongIdentityNonfiniteAimAndDefeatedPlayerExactlyOnce() {
        enemies.add(enemy(100, 0));
        ChainLightningCastInteractor handler = handler();
        handler.execute(new CastSpellInputData("fireball", 100, 0));
        handler.execute(new CastSpellInputData(null, 100, 0));
        for (double invalid : new double[] {Double.NaN, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY}) {
            handler.execute(new CastSpellInputData("chain_lightning", invalid, 0));
            handler.execute(new CastSpellInputData("chain_lightning", 100, invalid));
        }
        player.takeDamage(player.getMaxHealth());
        cast(100, 0);
        assertEquals(9, output.failures);
        assertEquals(0, output.successes);
        assertEquals(10, enemies.get(0).getHealth());
    }

    @Test
    void honoursInjectedDamageAndLeavesRemovalToEnemyOwner() {
        enemies.add(new Enemy(95, -5, 10, 10, 0, 2));
        new ChainLightningCastInteractor(data, sight, output, new ChainLightningSpell(),
                new ChainLightningSettings(4, 320, 64, 192, 2))
                .execute(new CastSpellInputData("chain_lightning", 100, 0));
        assertTrue(enemies.get(0).isDefeated());
        assertEquals(1, enemies.size());
        assertEquals(1, output.successes);
    }

    @Test
    void outputCopiesListsAndKeepsOldConstructorCompatible() {
        List<SpellPathOutputData.Point> points = new ArrayList<>(List.of(
                new SpellPathOutputData.Point(0, 0), new SpellPathOutputData.Point(100, 0)));
        SpellPathOutputData path = new SpellPathOutputData("chain_lightning", points);
        List<SpellPathOutputData> paths = new ArrayList<>(List.of(path));
        final CastSpellOutputData result =
                new CastSpellOutputData("chain_lightning", "Lightning", paths);
        points.clear();
        paths.clear();
        assertEquals(2, path.getPoints().size());
        assertSame(path, result.getPaths().get(0));
        assertThrows(UnsupportedOperationException.class, () -> path.getPoints().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.getPaths().clear());
        assertTrue(new CastSpellOutputData("fireball", "Fireball").getPaths().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> new SpellPathOutputData("chain_lightning", List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SpellPathOutputData.Point(Double.NaN, 0));
    }

    private void cast(double x, double y) {
        handler().execute(new CastSpellInputData("chain_lightning", x, y));
    }

    private ChainLightningCastInteractor handler() {
        return new ChainLightningCastInteractor(data, sight, output, new ChainLightningSpell(),
                new ChainLightningSettings(4, 320, 64, 192, 1));
    }

    private static Enemy enemy(double x, double y) {
        return new Enemy(x - 5, y - 5, 10, 10, 0, 10);
    }

    private static final class RecordingOutput implements CastSpellOutputBoundary {
        private int successes;
        private int failures;
        private CastSpellOutputData result;
        private String failure;

        @Override
        public void prepareSuccessView(CastSpellOutputData data) {
            successes++;
            result = data;
        }

        @Override
        public void prepareFailView(String message) {
            failures++;
            failure = message;
        }
    }
}
