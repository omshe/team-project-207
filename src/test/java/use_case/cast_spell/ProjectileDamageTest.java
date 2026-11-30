package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CrystalBurstSpell;
import entity.Enemy;
import entity.FireballSpell;
import entity.Projectile;
import entity.ProjectileDefinition;
import entity.Spell;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests how a projectile hit damages enemies: the enemy hit, and for a blast, its neighbours.
 *
 * <p>Every test fires one 24 x 16 projectile right from a spot 2 px left of the target slime,
 * so it hits on the first tick. Its impact centre is (128, 308), so a 96 px blast covers
 * x 80..176 and y 260..356.
 */
class ProjectileDamageTest {
    private static final double BLAST = 96;

    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<UpdateProjectilesOutputData> outputs = new ArrayList<>();
    private boolean playerDefeated;
    private final UpdateProjectilesInteractor interactor = new UpdateProjectilesInteractor(
            new Session(), outputData -> outputs.add(outputData), 960, 640,
            Map.of("fireball", new TerminalImpactBehavior(),
                    "crystal_core", new TerminalImpactBehavior()));

    /** In-memory projectiles and enemies. */
    private final class Session implements UpdateProjectilesDataAccessInterface {
        @Override
        public List<Projectile> getProjectiles() {
            return List.copyOf(projectiles);
        }

        @Override
        public void addProjectile(Projectile projectile) {
            projectiles.add(projectile);
        }

        @Override
        public boolean removeProjectile(Projectile projectile) {
            return projectiles.remove(projectile);
        }

        @Override
        public List<Enemy> getEnemies() {
            return List.copyOf(enemies);
        }

        @Override
        public boolean isPlayerDefeated() {
            return playerDefeated;
        }
    }

    private static Enemy slime(double left, double top, int health) {
        return new Enemy(left, top, 56, 34, 2, health);
    }

    private void fire(String type, int damage, double blastSize) {
        Spell spell = new CrystalBurstSpell();
        if (type.equals("fireball")) {
            spell = new FireballSpell();
        }
        ProjectileDefinition definition = new ProjectileDefinition(spell, type, 8, 24, 16,
                damage, blastSize);
        projectiles.add(new Projectile(definition, 114, 300, 8, 0));
        interactor.execute();
    }

    @Test
    void hitRemovesTheProjectilesDamageFromTheEnemyHit() {
        Enemy target = slime(140, 291, 3);
        enemies.add(target);

        fire("fireball", 1, 0);

        assertEquals(2, target.getHealth());
        assertFalse(target.isDefeated());
        assertTrue(projectiles.isEmpty());
    }

    @Test
    void crystalCoreDamageDefeatsThreeHealthEnemyInOneHit() {
        Enemy target = slime(140, 291, 3);
        enemies.add(target);

        fire("crystal_core", 3, 0);

        assertEquals(0, target.getHealth());
        assertTrue(target.isDefeated());
    }

    @Test
    void singleTargetHitLeavesNeighboursAlone() {
        Enemy target = slime(140, 291, 1);
        Enemy neighbour = slime(100, 340, 1);
        enemies.add(target);
        enemies.add(neighbour);

        fire("crystal_core", 3, 0);

        assertTrue(target.isDefeated());
        assertFalse(neighbour.isDefeated());
    }

    @Test
    void blastAlsoDamagesEnemiesOverlappingItsSquare() {
        Enemy target = slime(140, 291, 1);
        Enemy neighbour = slime(100, 340, 1);
        Enemy farAway = slime(300, 291, 1);
        enemies.add(target);
        enemies.add(neighbour);
        enemies.add(farAway);

        fire("fireball", 1, BLAST);

        assertTrue(target.isDefeated());
        assertTrue(neighbour.isDefeated());
        assertFalse(farAway.isDefeated());
    }

    @Test
    void enemyOnlyTouchingTheBlastEdgeIsNotHurt() {
        Enemy target = slime(140, 291, 1);
        Enemy justOutside = slime(100, 356, 1);
        enemies.add(target);
        enemies.add(justOutside);

        fire("fireball", 1, BLAST);

        assertFalse(justOutside.isDefeated());
    }

    @Test
    void enemyHitIsDamagedOnlyOnceEvenInsideItsOwnBlast() {
        Enemy target = slime(140, 291, 3);
        enemies.add(target);

        fire("fireball", 1, BLAST);

        assertEquals(2, target.getHealth());
    }

    @Test
    void blastSkipsEnemiesThatAreAlreadyDefeated() {
        Enemy target = slime(140, 291, 1);
        Enemy dying = slime(100, 340, 2);
        dying.defeat();
        dying.advanceDefeatTimer();
        enemies.add(target);
        enemies.add(dying);

        fire("fireball", 1, BLAST);

        assertEquals(2, dying.getHealth());
        assertEquals(1, dying.getTicksSinceDefeat());
    }

    @Test
    void projectilesFreezeOnceThePlayerIsDefeated() {
        Enemy target = slime(140, 291, 1);
        enemies.add(target);
        interactor.execute();
        playerDefeated = true;

        fire("fireball", 1, BLAST);
        interactor.execute();

        assertFalse(target.isDefeated());
        assertEquals(1, projectiles.size());
        assertEquals(114, projectiles.get(0).getX());
        UpdateProjectilesOutputData last = outputs.get(outputs.size() - 1);
        assertEquals(1, last.getTick());
        assertEquals(1, last.getProjectiles().size());
        assertEquals(114, last.getProjectiles().get(0).getX());
        assertTrue(last.getImpacts().isEmpty());
    }

    @Test
    void blastDamageCanLeaveToughNeighboursAlive() {
        Enemy target = slime(140, 291, 1);
        Enemy tough = slime(100, 340, 2);
        enemies.add(target);
        enemies.add(tough);

        fire("fireball", 1, BLAST);

        assertEquals(1, tough.getHealth());
        assertFalse(tough.isDefeated());
    }
}
