package use_case.generate_mob_waves;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import java.util.Objects;

/**
 * A ranged mob, like the skeleton archer, that keeps its distance and shoots arrows.
 *
 * <p>Distances are measured between the centres of the mob and the player. Each tick the mob
 * does one of these:
 * <ol>
 *   <li><b>Drawing its bow:</b> it stands still facing the player and counts the shot. On the
 *       release tick it fires one arrow from its centre straight at where the player's centre is
 *       at that moment, so a moving player can dodge it.</li>
 *   <li><b>Starting a shot:</b> if the player is within shooting range and its cooldown has run
 *       out, it starts drawing its bow and starts its cooldown.</li>
 *   <li><b>Moving:</b> otherwise it walks toward a player beyond shooting range, backs away from
 *       a player closer than its retreat range, and holds its ground in between.</li>
 * </ol>
 */
public final class RangedBehavior implements EnemyBehavior {
    private final double shootRange;
    private final double retreatRange;
    private final int releaseTicks;
    private final int shotTicks;
    private final int cooldownTicks;
    private final ArrowShot arrow;

    /**
     * Creates the behaviour.
     *
     * @param shootRange    largest centre distance at which it starts a shot; positive, finite
     * @param retreatRange  centre distance below which it backs away; not negative and less than
     *                      {@code shootRange}
     * @param releaseTicks  ticks from starting to draw until the arrow flies; at least 1
     * @param shotTicks     length of the whole shot, during which it stands still; at least
     *                      {@code releaseTicks}
     * @param cooldownTicks ticks from the start of one shot until the next may start; not
     *                      negative
     * @param arrow         the arrows it fires
     * @throws IllegalArgumentException if a value is out of range
     */
    public RangedBehavior(double shootRange, double retreatRange, int releaseTicks,
                          int shotTicks, int cooldownTicks, ArrowShot arrow) {
        if (!Double.isFinite(shootRange) || shootRange <= 0 || retreatRange < 0
                || retreatRange >= shootRange || cooldownTicks < 0) {
            throw new IllegalArgumentException("Invalid ranges or cooldown");
        }
        if (releaseTicks < 1 || shotTicks < releaseTicks) {
            throw new IllegalArgumentException("The arrow must fly within the shot");
        }
        this.shootRange = shootRange;
        this.retreatRange = retreatRange;
        this.releaseTicks = releaseTicks;
        this.shotTicks = shotTicks;
        this.cooldownTicks = cooldownTicks;
        this.arrow = Objects.requireNonNull(arrow);
    }

    @Override
    public void act(Enemy enemy, CombatContext context) {
        Hitbox player = context.getPlayerHitbox();
        if (enemy.isAttacking()) {
            enemy.standStill();
            enemy.faceToward(player);
            enemy.advanceAttackCooldown();
            if (enemy.advanceAttack()) {
                fireAt(enemy.getHitbox(), player, context);
            }
            return;
        }
        enemy.advanceAttackCooldown();
        double distance = centreDistance(enemy.getHitbox(), player);
        if (distance <= shootRange && enemy.isReadyToAttack()) {
            enemy.faceToward(player);
            enemy.startAttack(releaseTicks, shotTicks);
            enemy.startAttackCooldown(cooldownTicks);
            return;
        }
        if (distance > shootRange) {
            enemy.pursue(player, context.getMovementSpace());
        } else if (distance < retreatRange) {
            enemy.retreatFrom(player, context.getMovementSpace());
        } else {
            enemy.standStill();
            enemy.faceToward(player);
        }
    }

    /** Fires one arrow from the shooter's centre at the target's centre, if they differ. */
    private void fireAt(Hitbox shooter, Hitbox target, CombatContext context) {
        double deltaX = target.getCenterX() - shooter.getCenterX();
        double deltaY = target.getCenterY() - shooter.getCenterY();
        double distance = Math.hypot(deltaX, deltaY);
        if (distance == 0) {
            return;
        }
        double size = arrow.getSize();
        context.fireProjectile(new EnemyProjectile(shooter.getCenterX() - size / 2,
                shooter.getCenterY() - size / 2, size, size,
                deltaX / distance * arrow.getSpeed(), deltaY / distance * arrow.getSpeed(),
                arrow.getDamage()));
    }

    private static double centreDistance(Hitbox first, Hitbox second) {
        return Math.hypot(first.getCenterX() - second.getCenterX(),
                first.getCenterY() - second.getCenterY());
    }
}
