package use_case.generate_mob_waves;

/**
 * Immutable combat tuning for a mob wave: how tough each mob is and how it hurts the player.
 *
 * <p>Every mob starts with {@link #getEnemyHealth()} health. A living mob that touches the player
 * while its attack is ready deals {@link #getContactDamage()} damage, then waits
 * {@link #getAttackCooldownTicks()} ticks before it can attack again. Each mob has its own
 * cooldown, so several mobs touching the player can each hit. Each hit also knocks the player
 * {@link #getKnockbackDistance()} pixels straight away from the mob, spread over
 * {@link #getKnockbackTicks()} ticks during which the player cannot steer.
 */
public final class MobCombatSettings {
    private final int enemyHealth;
    private final int contactDamage;
    private final int attackCooldownTicks;
    private final double knockbackDistance;
    private final int knockbackTicks;

    /**
     * Creates combat settings without knockback.
     *
     * @param enemyHealth         starting health of each mob; must be at least 1
     * @param contactDamage       damage one mob attack deals to the player; 0 means mobs never
     *                            hurt the player; must not be negative
     * @param attackCooldownTicks ticks a mob waits after attacking before it can attack again;
     *                            must not be negative
     * @throws IllegalArgumentException if a value is out of range
     */
    public MobCombatSettings(int enemyHealth, int contactDamage, int attackCooldownTicks) {
        this(enemyHealth, contactDamage, attackCooldownTicks, 0, 0);
    }

    /**
     * Creates combat settings.
     *
     * @param enemyHealth         starting health of each mob; must be at least 1
     * @param contactDamage       damage one mob attack deals to the player; 0 means mobs never
     *                            hurt the player; must not be negative
     * @param attackCooldownTicks ticks a mob waits after attacking before it can attack again;
     *                            must not be negative
     * @param knockbackDistance   how far a hit pushes the player, in pixels; 0 for no push;
     *                            must be finite and not negative
     * @param knockbackTicks      over how many ticks the push is spread (the player is stunned
     *                            for that long); 0 for no push; must not be negative
     * @throws IllegalArgumentException if a value is out of range
     */
    public MobCombatSettings(int enemyHealth, int contactDamage, int attackCooldownTicks,
                             double knockbackDistance, int knockbackTicks) {
        if (!Double.isFinite(knockbackDistance) || knockbackDistance < 0 || knockbackTicks < 0) {
            throw new IllegalArgumentException("Knockback must be finite and not negative");
        }
        if (enemyHealth < 1) {
            throw new IllegalArgumentException("Enemy health must be at least 1, got "
                    + enemyHealth);
        }
        if (contactDamage < 0 || attackCooldownTicks < 0) {
            throw new IllegalArgumentException(
                    "Contact damage and attack cooldown must not be negative");
        }
        this.enemyHealth = enemyHealth;
        this.contactDamage = contactDamage;
        this.attackCooldownTicks = attackCooldownTicks;
        this.knockbackDistance = knockbackDistance;
        this.knockbackTicks = knockbackTicks;
    }

    /**
     * Returns settings for mobs that have 1 health and never hurt the player, which is how the
     * game behaved before combat was added.
     *
     * @return harmless, one-hit mob settings
     */
    public static MobCombatSettings harmless() {
        return new MobCombatSettings(1, 0, 0);
    }

    /**
     * Returns the starting health of each mob.
     *
     * @return at least 1
     */
    public int getEnemyHealth() {
        return enemyHealth;
    }

    /**
     * Returns the damage one mob attack deals to the player.
     *
     * @return not negative; 0 means mobs never hurt the player
     */
    public int getContactDamage() {
        return contactDamage;
    }

    /**
     * Returns how many ticks a mob waits after attacking before it can attack again.
     *
     * @return not negative
     */
    public int getAttackCooldownTicks() {
        return attackCooldownTicks;
    }

    /**
     * Returns how far one hit pushes the player.
     *
     * @return the knockback distance in pixels; 0 when hits do not push
     */
    public double getKnockbackDistance() {
        return knockbackDistance;
    }

    /**
     * Returns over how many ticks one hit's push is spread.
     *
     * @return the knockback (and stun) duration in ticks; 0 when hits do not push
     */
    public int getKnockbackTicks() {
        return knockbackTicks;
    }
}
