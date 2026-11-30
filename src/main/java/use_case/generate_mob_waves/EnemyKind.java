package use_case.generate_mob_waves;

import java.util.Objects;

/**
 * Immutable description of one kind of mob: its type ID, hitbox size, speed, starting health and
 * behaviour. The wave roster picks kinds; the interactor builds an enemy from each pick and runs
 * its behaviour every tick.
 */
public final class EnemyKind {
    private final String typeId;
    private final double width;
    private final double height;
    private final double speed;
    private final int maxHealth;
    private final EnemyBehavior behavior;

    /**
     * Creates a mob kind.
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
                     EnemyBehavior behavior) {
        this.typeId = Objects.requireNonNull(typeId);
        this.behavior = Objects.requireNonNull(behavior);
        if (typeId.isBlank() || width <= 0 || height <= 0 || speed < 0 || maxHealth < 1) {
            throw new IllegalArgumentException("Invalid mob kind " + typeId);
        }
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
    public EnemyBehavior getBehavior() {
        return behavior;
    }
}
