package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import java.util.Objects;

/**
 * A two-blow combo with a lunge: a first blow in place, then a straight dash at where the
 * player was and a second blow. It punishes a player who keeps just out of reach, but every
 * part of it is aimed once and then committed to, so it can be sidestepped.
 *
 * <p>Counting ticks from the start of the move:
 * <ol>
 *   <li>It locks its aim on the player's centre and marks the first blow's
 *       {@link StrikeZone} as its danger zone, then stands still until the first strike tick,
 *       when the first blow lands if the player touches that zone.</li>
 *   <li>Straight after the first blow it locks a new aim on the player's centre, and marks the
 *       second blow's zone (which travels with it from then on).</li>
 *   <li>From the lunge start until the second strike tick it dashes in a straight line toward
 *       that aimed point, several steps per tick. It barges through other mobs, slides along a
 *       wall or water in the way, and stops on touching the player. It does not turn to follow
 *       the player.</li>
 *   <li>On the second strike tick, the second blow lands if the player touches the zone in
 *       front of where the dash ended. It stands still for the rest of the move.</li>
 * </ol>
 * Both blows deal the same damage, and each one can be dodged on its own.
 */
public final class LungeComboMove implements TimedMove {
    private final String name;
    private final int damage;
    private final StrikeZone zone;
    private final int firstStrikeTicks;
    private final int lungeStartTicks;
    private final int secondStrikeTicks;
    private final int durationTicks;
    private final int lungeStepsPerTick;

    /**
     * Creates the move.
     *
     * @param name              the move's name, such as {@code "combo"}; not blank
     * @param damage            damage of each blow that lands; not negative
     * @param zone              the shape of the area each blow hits
     * @param firstStrikeTicks  ticks from the start to the first blow; at least 1
     * @param lungeStartTicks   ticks from the start until the dash begins; at least
     *                          {@code firstStrikeTicks}
     * @param secondStrikeTicks ticks from the start to the second blow, which ends the dash;
     *                          more than {@code lungeStartTicks}
     * @param durationTicks     length of the whole move; more than {@code secondStrikeTicks}
     * @param lungeStepsPerTick steps per tick during the dash (2 means twice the mob's speed);
     *                          at least 1
     * @throws NullPointerException     if the name or zone is null
     * @throws IllegalArgumentException if a value is out of range or the ticks are out of order
     */
    public LungeComboMove(String name, int damage, StrikeZone zone, int firstStrikeTicks,
                          int lungeStartTicks, int secondStrikeTicks, int durationTicks,
                          int lungeStepsPerTick) {
        this.name = Objects.requireNonNull(name);
        this.zone = Objects.requireNonNull(zone);
        if (name.isBlank() || damage < 0 || lungeStepsPerTick < 1) {
            throw new IllegalArgumentException("Invalid combo " + name);
        }
        if (firstStrikeTicks < 1 || lungeStartTicks < firstStrikeTicks
                || secondStrikeTicks <= lungeStartTicks || durationTicks <= secondStrikeTicks) {
            throw new IllegalArgumentException(
                    "The combo must strike, lunge, strike again and recover, in that order");
        }
        this.damage = damage;
        this.firstStrikeTicks = firstStrikeTicks;
        this.lungeStartTicks = lungeStartTicks;
        this.secondStrikeTicks = secondStrikeTicks;
        this.durationTicks = durationTicks;
        this.lungeStepsPerTick = lungeStepsPerTick;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void start(Enemy enemy, BossCombatContext context) {
        enemy.startAttack(name, firstStrikeTicks, durationTicks);
        aimAtPlayer(enemy, context);
    }

    @Override
    public void continueMove(Enemy enemy, BossCombatContext context) {
        // The enemy's own strike tick is the first blow; the second is counted here.
        boolean firstStrike = enemy.advanceAttack();
        int tick = enemy.getTicksIntoAttack();

        if (firstStrike) {
            strikeIfInZone(enemy, context);
            // Lock the dash on where the player is now; it will not follow them after this.
            aimAtPlayer(enemy, context);
        }

        boolean lunging = tick >= lungeStartTicks && tick < secondStrikeTicks;
        if (lunging) {
            dashTowardAim(enemy, context);
            enemy.markDangerZone(zone.lockedFor(enemy));
        } else {
            enemy.standStill();
        }

        if (tick == secondStrikeTicks) {
            strikeIfInZone(enemy, context);
        }
    }

    /** Locks the aim on the player's centre and marks the blow's zone from there. */
    private void aimAtPlayer(Enemy enemy, BossCombatContext context) {
        Hitbox player = context.getPlayerHitbox();
        enemy.aimAt(player.getCenterX(), player.getCenterY());
        enemy.markDangerZone(zone.lockedFor(enemy));
    }

    /**
     * Takes this tick's dash steps toward the aimed point (where the enemy's centre would sit
     * on it), stopping early on touching the player. It barges through other mobs, which crowd
     * the player and would otherwise stop almost every dash dead. A wall or water in the way
     * makes it slide along the obstacle, still heading for the same locked point.
     */
    private void dashTowardAim(Enemy enemy, BossCombatContext context) {
        double goalLeft = enemy.getAimX() - enemy.getWidth() / 2;
        double goalTop = enemy.getAimY() - enemy.getHeight() / 2;
        enemy.standStill();
        for (int step = 0; step < lungeStepsPerTick; step++) {
            if (enemy.getHitbox().touches(context.getPlayerHitbox())) {
                return;
            }
            enemy.moveToward(goalLeft, goalTop, context.getGroundSpace());
        }
    }

    /** Lands a blow if the player touches the zone in front of the enemy, then clears it. */
    private void strikeIfInZone(Enemy enemy, BossCombatContext context) {
        Hitbox area = zone.lockedFor(enemy);
        enemy.clearDangerZone();
        if (StrikeZone.lands(area, context.getPlayerHitbox())) {
            context.hitPlayer(damage, enemy.getHitbox());
        }
    }
}
