package interface_adapter.enemy_wave;

/**
 * Immutable, display-ready values for the boss health bar at the top of the screen: which kind
 * of boss it is (so the view can pick its portrait), its name as shown, its health, and whether
 * it is enraged.
 */
public class BossBarDisplayData {
    private final String typeId;
    private final String name;
    private final int health;
    private final int maxHealth;
    private final boolean enraged;

    /**
     * Creates the values.
     *
     * @param typeId    which kind of boss it is, such as {@code "werebear"}
     * @param name      the boss's name as shown, such as "Werebear"
     * @param health    current health, between 0 and {@code maxHealth}
     * @param maxHealth starting health, at least 1
     * @param enraged   whether the boss is enraged
     */
    public BossBarDisplayData(String typeId, String name, int health, int maxHealth,
                              boolean enraged) {
        this.typeId = typeId;
        this.name = name;
        this.health = health;
        this.maxHealth = maxHealth;
        this.enraged = enraged;
    }

    /**
     * Returns which kind of boss it is.
     *
     * @return the type ID, such as {@code "werebear"}
     */
    public String getTypeId() {
        return typeId;
    }

    /**
     * Returns the boss's name as shown.
     *
     * @return for example "Werebear"
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the boss's current health.
     *
     * @return between 0 and {@link #getMaxHealth()}
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the boss's starting health.
     *
     * @return at least 1
     */
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Returns whether the boss is enraged.
     *
     * @return {@code true} in its enraged phase
     */
    public boolean isEnraged() {
        return enraged;
    }
}
