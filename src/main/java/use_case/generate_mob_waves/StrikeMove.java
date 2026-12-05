package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import java.util.Objects;

/**
 * A move with a single directional blow, like a claw swipe. When it starts, the mob locks its
 * aim on the player's centre and marks the {@link StrikeZone} it will hit as its danger zone,
 * then stands still through the wind-up. On the strike tick the blow lands only if the player
 * still touches that zone, so a player who steps sideways out of it, or gets behind the mob,
 * dodges it.
 */
public final class StrikeMove implements TimedMove {
    private final String name;
    private final int damage;
    private final StrikeZone zone;
    private final int strikeTicks;
    private final int durationTicks;

    /**
     * Creates the move.
     *
     * @param name          the move's name, such as {@code "swipe"}; not blank
     * @param damage        damage when the blow lands; not negative
     * @param zone          the shape of the area the blow hits
     * @param strikeTicks   ticks from the start of the move to the blow (the wind-up); at least 1
     * @param durationTicks length of the whole move; at least {@code strikeTicks}
     * @throws NullPointerException     if the name or zone is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public StrikeMove(String name, int damage, StrikeZone zone, int strikeTicks,
                      int durationTicks) {
        this.name = Objects.requireNonNull(name);
        this.zone = Objects.requireNonNull(zone);
        if (name.isBlank() || damage < 0) {
            throw new IllegalArgumentException("Invalid strike " + name);
        }
        if (strikeTicks < 1 || durationTicks < strikeTicks) {
            throw new IllegalArgumentException("The blow must land within the move");
        }
        this.damage = damage;
        this.strikeTicks = strikeTicks;
        this.durationTicks = durationTicks;
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Returns how far past the mob's edge the blow reaches.
     *
     * @return the reach, in pixels
     */
    public double getReach() {
        return zone.getReach();
    }

    /**
     * Returns whether the blow, aimed at the player right now, would hit it.
     *
     * @param attacker the mob that would strike
     * @param player   the player's hitbox
     * @return {@code true} if the player is inside the zone it would aim at
     */
    public boolean wouldHit(Enemy attacker, Hitbox player) {
        return zone.wouldHit(attacker, player);
    }

    @Override
    public void start(Enemy enemy, BossCombatContext context) {
        Hitbox player = context.getPlayerHitbox();
        enemy.startAttack(name, strikeTicks, durationTicks);
        enemy.aimAt(player.getCenterX(), player.getCenterY());
        enemy.markDangerZone(zone.lockedFor(enemy));
    }

    @Override
    public void continueMove(Enemy enemy, BossCombatContext context) {
        enemy.standStill();
        boolean strikes = enemy.advanceAttack();
        if (strikes) {
            Hitbox area = zone.lockedFor(enemy);
            enemy.clearDangerZone();
            if (StrikeZone.lands(area, context.getPlayerHitbox())) {
                context.hitPlayer(damage, enemy.getHitbox());
            }
        }
    }
}
