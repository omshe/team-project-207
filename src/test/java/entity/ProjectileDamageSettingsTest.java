package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the damage and blast settings on projectile definitions and projectiles. */
class ProjectileDamageSettingsTest {
    private final Spell fireball = new FireballSpell();

    @Test
    void definitionsDefaultToOneDamageAndNoBlast() {
        ProjectileDefinition definition = new ProjectileDefinition(fireball, "fireball", 8, 24, 16);

        assertEquals(ProjectileDefinition.DEFAULT_DAMAGE, definition.getDamage());
        assertEquals(1, definition.getDamage());
        assertEquals(0, definition.getBlastSize());
    }

    @Test
    void projectileCopiesItsDefinitionsDamage() {
        ProjectileDefinition definition = new ProjectileDefinition(fireball, "fireball", 8, 24,
                16, 3, 96);

        Projectile projectile = new Projectile(definition, 0, 0, 8, 0);

        assertEquals(3, projectile.getDamage());
        assertEquals(96, projectile.getBlastSize());
    }

    @Test
    void compatibilityProjectileDealsDefaultDamageWithoutBlast() {
        Projectile projectile = new Projectile(fireball, 0, 0, 8, 0, 24, 16);

        assertEquals(ProjectileDefinition.DEFAULT_DAMAGE, projectile.getDamage());
        assertEquals(0, projectile.getBlastSize());
    }

    @Test
    void projectileCanBeToldToPassThroughOneEnemy() {
        Projectile shard = new Projectile(fireball, 0, 0, 8, 0, 8, 8);
        Enemy struck = new Enemy(0, 0, 10, 10, 1);
        final Enemy other = new Enemy(0, 0, 10, 10, 1);

        assertFalse(shard.ignores(struck));
        shard.ignoreEnemy(struck);

        assertTrue(shard.ignores(struck));
        assertFalse(shard.ignores(other));
        assertFalse(shard.ignores(null));
    }

    @Test
    void rejectsNegativeDamageOrBadBlastSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileDefinition(fireball, "fireball", 8, 24, 16, -1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileDefinition(fireball, "fireball", 8, 24, 16, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> new ProjectileDefinition(
                fireball, "fireball", 8, 24, 16, 1, Double.POSITIVE_INFINITY));
    }
}
