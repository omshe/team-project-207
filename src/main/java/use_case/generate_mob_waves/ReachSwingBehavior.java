package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;

/**
 * A slow melee brute, like the orc, that swings a weapon at the player from a short distance.
 *
 * <p>Each tick the mob does one of three things:
 * <ol>
 *   <li><b>Swinging:</b> it stands still and counts the swing. On the strike tick the blow lands
 *       only if the player is still within reach, so a player who steps back in time dodges
 *       it.</li>
 *   <li><b>Starting a swing:</b> if its cooldown has run out and the player is within reach, it
 *       turns to the player, starts the swing (the wind-up the player can see) and starts its
 *       cooldown.</li>
 *   <li><b>Chasing:</b> otherwise it chases the player like any other mob.</li>
 * </ol>
 * "Within reach" means the gap between the two hitboxes is at most the reach on both axes.
 */
public final class ReachSwingBehavior implements EnemyBehavior {
    private final int damage;
    private final double reach;
    private final int strikeTicks;
    private final int swingTicks;
    private final int cooldownTicks;

    /**
     * Creates the behaviour.
     *
     * @param damage        damage when a blow lands; must not be negative
     * @param reach         largest gap between the hitboxes at which the swing hits, in pixels;
     *                      must be finite and not negative
     * @param strikeTicks   ticks from the start of the swing to the blow (the wind-up); at
     *                      least 1
     * @param swingTicks    length of the whole swing, during which the mob stands still; at least
     *                      {@code strikeTicks}
     * @param cooldownTicks ticks from the start of one swing until the next may start; not
     *                      negative
     * @throws IllegalArgumentException if a value is out of range
     */
    public ReachSwingBehavior(int damage, double reach, int strikeTicks, int swingTicks,
                              int cooldownTicks) {
        if (damage < 0 || !Double.isFinite(reach) || reach < 0 || cooldownTicks < 0) {
            throw new IllegalArgumentException(
                    "Damage, reach and cooldown must be finite and not negative");
        }
        if (strikeTicks < 1 || swingTicks < strikeTicks) {
            throw new IllegalArgumentException("The blow must land within the swing");
        }
        this.damage = damage;
        this.reach = reach;
        this.strikeTicks = strikeTicks;
        this.swingTicks = swingTicks;
        this.cooldownTicks = cooldownTicks;
    }

    @Override
    public void act(Enemy enemy, CombatContext context) {
        Hitbox player = context.getPlayerHitbox();
        if (enemy.isAttacking()) {
            enemy.standStill();
            enemy.advanceAttackCooldown();
            boolean strikes = enemy.advanceAttack();
            if (strikes && isWithinReach(enemy.getHitbox(), player)) {
                context.hitPlayer(damage, enemy.getHitbox());
            }
            return;
        }
        enemy.advanceAttackCooldown();
        if (enemy.isReadyToAttack() && isWithinReach(enemy.getHitbox(), player)) {
            enemy.faceToward(player);
            enemy.startAttack(strikeTicks, swingTicks);
            enemy.startAttackCooldown(cooldownTicks);
            return;
        }
        enemy.pursue(player, context.getMovementSpace());
    }

    private boolean isWithinReach(Hitbox attacker, Hitbox player) {
        return attacker.separationFrom(player) <= reach + Hitbox.CONTACT_TOLERANCE;
    }
}
