package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.FireballSpell;
import entity.Player;
import entity.Projectile;
import entity.ProjectileDefinition;
import entity.ProjectileSpawn;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests validation paths for spell definitions, contact geometry and child projectiles. */
class CastSpellValidationTest {
    private final Memory data = new Memory();
    private final Output output = new Output();
    private final FireballSpell spell = new FireballSpell();

    /** Verifies that a definition cannot be registered under another spell's identifier. */
    @Test
    void mismatchedDefinitionKeyIsRejected() {
        ProjectileDefinition definition = new ProjectileDefinition(spell, "fireball", 8, 16, 16);

        assertThrows(IllegalArgumentException.class,
                () -> new CastSpellInteractor(data, output,
                        Map.of("different_spell", definition)));

        assertTrue(data.projectiles.isEmpty());
        assertEquals(0, output.successes);
        assertEquals(0, output.failures);
    }

    /** Verifies that every contact coordinate and velocity rejects NaN and either infinity. */
    @Test
    void nonFiniteContactGeometryIsRejected() {
        double[] invalidValues = {
                Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
        };
        for (double invalid : invalidValues) {
            for (int component = 0; component < 4; component++) {
                double[] geometry = {62, 84, 20, 0};
                geometry[component] = invalid;

                assertThrows(IllegalArgumentException.class,
                        () -> new ProjectileImpactContext(
                                geometry[0], geometry[1], geometry[2], geometry[3]),
                        "Component " + component + " must reject " + invalid);
            }
        }
    }

    /** Verifies that a missing child strategy fails before damage, removal or publication. */
    @Test
    void missingChildImpactBehaviorIsRejectedBeforeApplyingImpact() {
        ProjectileDefinition parentDefinition =
                new ProjectileDefinition(spell, "fireball", 20, 16, 16);
        ProjectileDefinition childDefinition =
                new ProjectileDefinition(spell, "unregistered_child", 10, 8, 8);
        Projectile parent = new Projectile(parentDefinition, 50, 76, 20, 0);
        Enemy victim = new Enemy(70, 80, 10, 10, 0);
        data.projectiles.add(parent);
        data.enemies.add(victim);
        final int initialHealth = victim.getHealth();
        ProjectileImpactBehavior spawnChild = context -> List.of(new ProjectileSpawn(
                childDefinition, context.getCenterX(), context.getCenterY(), 10, 0));
        UpdateProjectilesInteractor interactor = new UpdateProjectilesInteractor(
                data, output, 200, 220, Map.of("fireball", spawnChild));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> interactor.execute());

        assertEquals("No impact behavior for unregistered_child", error.getMessage());
        assertEquals(1, data.projectiles.size());
        assertSame(parent, data.projectiles.get(0));
        assertEquals(initialHealth, victim.getHealth());
        assertEquals(0, output.presentations);
    }

    /** Shares live entities through the same narrow interfaces as the production storage. */
    private static final class Memory
            implements CastSpellDataAccessInterface, UpdateProjectilesDataAccessInterface {
        private final Player player = new Player(20, 80, 8, 4);
        private final List<Projectile> projectiles = new ArrayList<>();
        private final List<Enemy> enemies = new ArrayList<>();

        /** {@inheritDoc} */
        @Override
        public Player getPlayer() {
            return player;
        }

        /** {@inheritDoc} */
        @Override
        public void addProjectile(Projectile projectile) {
            projectiles.add(projectile);
        }

        /** {@inheritDoc} */
        @Override
        public List<Projectile> getProjectiles() {
            return List.copyOf(projectiles);
        }

        /** {@inheritDoc} */
        @Override
        public boolean removeProjectile(Projectile projectile) {
            return projectiles.remove(projectile);
        }

        /** {@inheritDoc} */
        @Override
        public List<Enemy> getEnemies() {
            return List.copyOf(enemies);
        }

        /** {@inheritDoc} */
        @Override
        public boolean isPlayerDefeated() {
            return !player.isAlive();
        }
    }

    /** Records boundary calls without Swing or persistence. */
    private static final class Output
            implements CastSpellOutputBoundary, UpdateProjectilesOutputBoundary {
        private int successes;
        private int failures;
        private int presentations;

        /** {@inheritDoc} */
        @Override
        public void prepareSuccessView(CastSpellOutputData result) {
            successes++;
        }

        /** {@inheritDoc} */
        @Override
        public void prepareFailView(String message) {
            failures++;
        }

        /** {@inheritDoc} */
        @Override
        public void present(UpdateProjectilesOutputData result) {
            presentations++;
        }
    }
}
