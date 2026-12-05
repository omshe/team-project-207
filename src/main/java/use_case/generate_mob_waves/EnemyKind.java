package use_case.generate_mob_waves;

import java.util.Objects;

/**
 * Immutable description of one kind of mob: its type ID, hitbox size, speed, starting health,
 * behaviour, whether it is a boss, and the least health clearing a wave that holds it earns the
 * player. The wave roster picks kinds; the interactor builds an enemy from each pick and runs
 * its behaviour every tick.
 */
public final class EnemyKind {
    private final String typeId;
    private final double width;
    private final double height;
    private final double speed;
    private final int maxHealth;
    /** Works with the full context every mob is given, so it may need only part of it. */
    private final EnemyBehavior<? super BossCombatContext> behavior;
    private final boolean boss;
    private final int clearHeal;

    /**
     * Creates an ordinary (not boss) mob kind that adds nothing to a wave's heal.
     *
     * @param typeId    stable name of the kind, such as {@code "slime"}; not blank
     * @param width     hitbox width in pixels; positive
     * @param height    hitbox height in pixels; positive
     * @param speed     largest distance moved per tick, in pixels; not negative
     * @param maxHealth starting health; at least 1
     * @param behavior  how the kind moves and attacks
     * @throws NullPointerException     if the type ID or behaviour is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public EnemyKind(String typeId, double width, double height, double speed, int maxHealth,
                     EnemyBehavior<? super BossCombatContext> behavior) {
        this(typeId, width, height, speed, maxHealth, behavior, false, 0);
    }

    /**
     * Creates a mob kind.
     *
     * @param typeId    stable name of the kind, such as {@code "werebear"}; not blank
     * @param width     hitbox width in pixels; positive
     * @param height    hitbox height in pixels; positive
     * @param speed     largest distance moved per tick, in pixels; not negative
     * @param maxHealth starting health; at least 1
     * @param behavior  how the kind moves and attacks
     * @param boss      whether it is a boss, which the game shows with a boss health bar
     * @param clearHeal the least health the player regains for clearing a wave that holds this
     *                  kind; not negative (0 adds nothing to the usual heal)
     * @throws NullPointerException     if the type ID or behaviour is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public EnemyKind(String typeId, double width, double height, double speed, int maxHealth,
                     EnemyBehavior<? super BossCombatContext> behavior, boolean boss,
                     int clearHeal) {
        this.typeId = Objects.requireNonNull(typeId);
        this.behavior = Objects.requireNonNull(behavior);
        if (typeId.isBlank() || width <= 0 || height <= 0 || speed < 0 || maxHealth < 1
                || clearHeal < 0) {
            throw new IllegalArgumentException("Invalid mob kind " + typeId);
        }
        this.boss = boss;
        this.clearHeal = clearHeal;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.maxHealth = maxHealth;
    }

    /**
     * Returns the kind's stable name.
     *
     * @return the type ID, such as {@code "slime"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns the hitbox width.
     *
     * @return width in pixels
     */
    public double getWidth() {
        return width;
    }

    /**
     * Returns the hitbox height.
     *
     * @return height in pixels
     */
    public double getHeight() {
        return height;
    }

    /**
     * Returns the speed.
     *
     * @return largest distance moved per tick, in pixels
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns the starting health.
     *
     * @return at least 1
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Returns how the kind moves and attacks.
     *
     * @return the behaviour shared by every mob of this kind
     */
    public EnemyBehavior<? super BossCombatContext> getBehavior() {
        return behavior;
    }

    /**
     * Returns whether this kind is a boss.
     *
     * @return {@code true} for a boss, which the game shows with a boss health bar
     */
    public boolean isBoss() {
        return boss;
    }

    /**
     * Returns the least health clearing a wave that holds this kind earns the player.
     *
     * @return not negative; 0 means it adds nothing to the usual heal
     */
    public int getClearHeal() {
        return clearHeal;
    }

    /**
     * Returns the same kind with a different starting health, for example a boss that grows
     * tougher each time it returns. The type ID and behaviour are shared, so mobs of both
     * kinds act the same way.
     *
     * @param newMaxHealth the copy's starting health; at least 1
     * @return a new kind that differs from this one only in its starting health
     * @throws IllegalArgumentException if {@code newMaxHealth} is below 1
     */
    public EnemyKind withMaxHealth(int newMaxHealth) {
        return new EnemyKind(typeId, width, height, speed, newMaxHealth, behavior, boss,
                clearHeal);
    }
}
