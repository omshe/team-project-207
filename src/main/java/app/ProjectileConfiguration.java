package app;

import entity.ProjectileDefinition;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import use_case.cast_spell.ProjectileImpactBehavior;
import view.ProjectileSprite;

/** Validates and holds the projectile registries assembled by application wiring. */
final class ProjectileConfiguration {
    private final List<ProjectileDefinition> definitions;
    private final Map<String, ProjectileDefinition> castDefinitions;
    private final Map<String, ProjectileImpactBehavior> impactBehaviors;
    private final Map<String, ProjectileSprite> sprites;

    /**
     * Checks the complete set of configured types, including secondary-only projectiles.
     *
     * @param definitions all projectile definitions that application wiring can create
     * @param castDefinitions launch definitions indexed by spell ID, using registered instances
     * @param impactBehaviors strategies indexed by projectile type
     * @param sprites loaded renderers indexed by projectile type
     * @throws NullPointerException if an argument or collection entry is null
     * @throws IllegalArgumentException if a type is duplicated or a cast registration is invalid
     * @throws IllegalStateException if a defined projectile lacks a strategy or renderer
     */
    ProjectileConfiguration(List<ProjectileDefinition> definitions,
                            Map<String, ProjectileDefinition> castDefinitions,
                            Map<String, ProjectileImpactBehavior> impactBehaviors,
                            Map<String, ProjectileSprite> sprites) {
        this.definitions = List.copyOf(definitions);
        this.castDefinitions = Map.copyOf(castDefinitions);
        this.impactBehaviors = Map.copyOf(impactBehaviors);
        this.sprites = Map.copyOf(sprites);
        Map<String, ProjectileDefinition> byType = new HashMap<>();
        for (ProjectileDefinition definition : this.definitions) {
            String type = definition.getProjectileTypeId();
            if (byType.putIfAbsent(type, definition) != null) {
                throw new IllegalArgumentException("Duplicate projectile type: " + type);
            }
            if (!this.impactBehaviors.containsKey(type)) {
                throw new IllegalStateException("No impact behavior for " + type);
            }
            if (!this.sprites.containsKey(type)) {
                throw new IllegalStateException("No sprite for " + type);
            }
        }
        for (Map.Entry<String, ProjectileDefinition> entry : this.castDefinitions.entrySet()) {
            ProjectileDefinition definition = entry.getValue();
            if (!entry.getKey().equals(definition.getSpell().getId())) {
                throw new IllegalArgumentException("Cast key must match its spell ID");
            }
            if (byType.get(definition.getProjectileTypeId()) != definition) {
                throw new IllegalArgumentException("Cast definition is not registered: "
                        + definition.getProjectileTypeId());
            }
        }
    }

    /**
     * Returns every configured projectile definition, including secondary-only types.
     *
     * @return the immutable complete definition list used for startup validation
     */
    List<ProjectileDefinition> getDefinitions() {
        return definitions;
    }

    /**
     * Returns the definitions available to the casting use case.
     *
     * @return an immutable map indexed by spell ID
     */
    Map<String, ProjectileDefinition> getCastDefinitions() {
        return castDefinitions;
    }

    /**
     * Returns the strategies for initial and secondary projectiles.
     *
     * @return an immutable map indexed by projectile type
     */
    Map<String, ProjectileImpactBehavior> getImpactBehaviors() {
        return impactBehaviors;
    }

    /**
     * Returns the loaded renderers for initial and secondary projectiles.
     *
     * @return an immutable map indexed by projectile type; renderer instances are shared
     */
    Map<String, ProjectileSprite> getSprites() {
        return sprites;
    }
}
