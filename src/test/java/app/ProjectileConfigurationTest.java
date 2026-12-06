package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CrystalBurstSpell;
import entity.FireballSpell;
import entity.ProjectileDefinition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.ProjectileImpactBehavior;
import view.ProjectileSprite;

/** Checks real startup registrations and rejects incomplete wiring before any game tick. */
class ProjectileConfigurationTest {
    private final ProjectileConfiguration production = Main.createProjectileConfiguration(
            new FireballSpell(), new CrystalBurstSpell());
    private final ProjectileDefinition core = production.getCastDefinitions().get("crystal_burst");
    private final ProjectileDefinition shard = production.getDefinitions().stream()
            .filter(definition -> definition.getProjectileTypeId().equals("crystal_shard"))
            .findFirst().orElseThrow();

    @Test
    void productionConfigurationIncludesNonCastableShardStrategiesAndSprites() {
        assertEquals(Set.of("fireball", "crystal_burst"),
                production.getCastDefinitions().keySet());
        assertEquals("crystal_core", core.getProjectileTypeId());
        Set<String> types = Set.of("fireball", "crystal_core", "crystal_shard");
        assertEquals(types, production.getDefinitions().stream()
                .map(definition -> definition.getProjectileTypeId()).collect(Collectors.toSet()));
        assertEquals(types, production.getImpactBehaviors().keySet());
        assertEquals(types, production.getSprites().keySet());
        assertFalse(production.getCastDefinitions().values().stream().anyMatch(
                definition -> definition.getProjectileTypeId().equals("crystal_shard")));
    }

    @Test
    void productionSpellsDealTheAgreedDamage() {
        ProjectileDefinition fireball = production.getCastDefinitions().get("fireball");

        // Fireball: 1 damage to everything in a 3 x 3 tile (96 px) square around the impact.
        assertEquals(1, fireball.getDamage());
        assertEquals(96, fireball.getBlastSize());
        // Crystal Burst: the core hits one enemy for 3; each shard hits one enemy for 1.
        assertEquals(3, core.getDamage());
        assertEquals(0, core.getBlastSize());
        assertEquals(1, shard.getDamage());
        assertEquals(0, shard.getBlastSize());
    }

    @Test
    void missingCoreStrategyFailsDuringConfiguration() {
        Map<String, ProjectileImpactBehavior> behaviors =
                new HashMap<>(production.getImpactBehaviors());
        behaviors.remove(core.getProjectileTypeId());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> configuration(behaviors, production.getSprites()));
        assertTrue(error.getMessage().contains(core.getProjectileTypeId()));
    }

    @Test
    void missingSecondaryShardStrategyFailsBeforeAnyCoreCanSplit() {
        Map<String, ProjectileImpactBehavior> behaviors =
                new HashMap<>(production.getImpactBehaviors());
        behaviors.remove(shard.getProjectileTypeId());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> configuration(behaviors, production.getSprites()));
        assertTrue(error.getMessage().contains(shard.getProjectileTypeId()));
    }

    @Test
    void missingCoreSpriteFailsDuringConfiguration() {
        Map<String, ProjectileSprite> sprites = new HashMap<>(production.getSprites());
        sprites.remove(core.getProjectileTypeId());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> configuration(production.getImpactBehaviors(), sprites));
        assertTrue(error.getMessage().contains(core.getProjectileTypeId()));
    }

    @Test
    void missingSecondaryShardSpriteFailsBeforeAnyCoreCanSplit() {
        Map<String, ProjectileSprite> sprites = new HashMap<>(production.getSprites());
        sprites.remove(shard.getProjectileTypeId());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> configuration(production.getImpactBehaviors(), sprites));
        assertTrue(error.getMessage().contains(shard.getProjectileTypeId()));
    }

    @Test
    void duplicateProjectileTypesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileConfiguration(List.of(core, core),
                        Map.of("crystal_burst", core), production.getImpactBehaviors(),
                        production.getSprites()));
    }

    @Test
    void castKeyMustMatchTheDefinitionSpell() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileConfiguration(List.of(core, shard),
                        Map.of("wrong_spell", core), production.getImpactBehaviors(),
                        production.getSprites()));
    }

    @Test
    void launchCannotUseAnUnregisteredDefinition() {
        ProjectileDefinition unknown = new ProjectileDefinition(
                new CrystalBurstSpell(), "unknown_type", 8, 16, 16);
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileConfiguration(List.of(core, shard),
                        Map.of("crystal_burst", unknown), production.getImpactBehaviors(),
                        production.getSprites()));
    }

    @Test
    void callerMutationCannotInvalidateValidatedRegistries() {
        List<ProjectileDefinition> definitions = new ArrayList<>(production.getDefinitions());
        Map<String, ProjectileDefinition> casts = new HashMap<>(production.getCastDefinitions());
        Map<String, ProjectileImpactBehavior> behaviors =
                new HashMap<>(production.getImpactBehaviors());
        Map<String, ProjectileSprite> sprites = new HashMap<>(production.getSprites());
        final ProjectileConfiguration configuration =
                new ProjectileConfiguration(definitions, casts, behaviors, sprites);
        definitions.clear();
        casts.clear();
        behaviors.clear();
        sprites.clear();
        assertEquals(core, configuration.getCastDefinitions().get("crystal_burst"));
        assertTrue(configuration.getImpactBehaviors().containsKey(shard.getProjectileTypeId()));
        assertTrue(configuration.getSprites().containsKey(shard.getProjectileTypeId()));
        assertThrows(UnsupportedOperationException.class,
                () -> configuration.getCastDefinitions().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> configuration.getImpactBehaviors().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> configuration.getSprites().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> configuration.getDefinitions().clear());
    }

    private ProjectileConfiguration configuration(Map<String, ProjectileImpactBehavior> behaviors,
                                                  Map<String, ProjectileSprite> sprites) {
        return new ProjectileConfiguration(production.getDefinitions(),
                production.getCastDefinitions(), behaviors, sprites);
    }
}
