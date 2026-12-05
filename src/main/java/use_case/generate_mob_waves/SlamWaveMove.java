package use_case.generate_mob_waves;

import entity.Enemy;
import java.util.Objects;

/**
 * A ground slam that sends a shockwave at the player. The mob turns to the player and stands
 * still through the wind-up; on the strike tick it launches its {@link GroundWave} toward
 * where the player is at that moment. The wave, not the slam, does the damage, so the player
 * dodges it by stepping out of its path, ducking behind a wall, or staying out of range.
 */
public final class SlamWaveMove implements TimedMove {
    private final String name;
    private final int strikeTicks;
    private final int durationTicks;
    private final GroundWave wave;

    /**
     * Creates the move.
     *
     * @param name          the move's name, such as {@code "slam"}; not blank
     * @param strikeTicks   ticks from the start of the move to the slam; at least 1
     * @param durationTicks length of the whole move; at least {@code strikeTicks}
     * @param wave          the shockwave it sends
     * @throws NullPointerException     if the name or wave is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public SlamWaveMove(String name, int strikeTicks, int durationTicks, GroundWave wave) {
        this.name = Objects.requireNonNull(name);
        this.wave = Objects.requireNonNull(wave);
        if (name.isBlank()) {
            throw new IllegalArgumentException("A slam needs a name");
        }
        if (strikeTicks < 1 || durationTicks < strikeTicks) {
            throw new IllegalArgumentException("The slam must land within the move");
        }
        this.strikeTicks = strikeTicks;
        this.durationTicks = durationTicks;
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Returns whether a shockwave sent now would reach the player (in range, along clear
     * ground), so the mob never slams for nothing.
     *
     * @param enemy   the mob that would slam
     * @param context the player's position and the ground
     * @return {@code true} if the wave would get there
     */
    public boolean hasClearShot(Enemy enemy, BossCombatContext context) {
        return wave.wouldReach(enemy.getHitbox(), context.getPlayerHitbox(), context);
    }

    @Override
    public void start(Enemy enemy, BossCombatContext context) {
        enemy.faceToward(context.getPlayerHitbox());
        enemy.startAttack(name, strikeTicks, durationTicks);
    }

    @Override
    public void continueMove(Enemy enemy, BossCombatContext context) {
        enemy.standStill();
        boolean strikes = enemy.advanceAttack();
        if (strikes) {
            context.fireProjectile(wave.launch(enemy.getHitbox(), context.getPlayerHitbox()));
        }
    }
}
