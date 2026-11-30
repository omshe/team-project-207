package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;

/**
 * A melee mob that chases the player and hurts it by touching it, like the slime.
 *
 * <p>Each tick the mob chases the player, then counts down its attack cooldown. If it is touching
 * the player and its attack is ready, it deals its damage and starts the cooldown.
 */
public final class ContactBehavior implements EnemyBehavior {
    private final int damage;
    private final int cooldownTicks;

    /**
     * Creates the behaviour.
     *
     * @param damage        damage per hit; 0 means the mob never hurts the player; must not be
     *                      negative
     * @param cooldownTicks ticks to wait after a hit before the next one; must not be negative
     * @throws IllegalArgumentException if a value is negative
     */
    public ContactBehavior(int damage, int cooldownTicks) {
        if (damage < 0 || cooldownTicks < 0) {
            throw new IllegalArgumentException("Damage and cooldown must not be negative");
        }
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
    }

    @Override
    public void act(Enemy enemy, CombatContext context) {
        Hitbox player = context.getPlayerHitbox();
        enemy.pursue(player, context.getMovementSpace());
        enemy.advanceAttackCooldown();
        if (damage > 0 && enemy.isReadyToAttack() && enemy.getHitbox().touches(player)) {
            context.hitPlayer(damage, enemy.getHitbox());
            enemy.startAttackCooldown(cooldownTicks);
        }
    }
}
