package use_case.generate_mob_waves;

import entity.Enemy;
import java.util.Objects;

/**
 * A move that only shows something, like a boss roaring as it becomes enraged: the mob turns to
 * the player and stands still for the whole move, and nothing is hit.
 */
public final class RoarMove implements TimedMove {
    private final String name;
    private final int durationTicks;

    /**
     * Creates the move.
     *
     * @param name          the move's name, such as {@code "roar"}; not blank
     * @param durationTicks how long the mob stands still; at least 1
     * @throws NullPointerException     if the name is null
     * @throws IllegalArgumentException if the name is blank or the duration is below 1
     */
    public RoarMove(String name, int durationTicks) {
        this.name = Objects.requireNonNull(name);
        if (name.isBlank() || durationTicks < 1) {
            throw new IllegalArgumentException("Invalid roar " + name);
        }
        this.durationTicks = durationTicks;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void start(Enemy enemy, BossCombatContext context) {
        enemy.faceToward(context.getPlayerHitbox());
        // Nothing lands, so the "strike" is simply the move's last tick.
        enemy.startAttack(name, durationTicks, durationTicks);
    }

    @Override
    public void continueMove(Enemy enemy, BossCombatContext context) {
        enemy.standStill();
        enemy.advanceAttack();
    }
}
