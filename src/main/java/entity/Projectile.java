package entity;

import java.util.Objects;

/**
 * A moving spell projectile with a position, fixed velocity, rectangular hitbox and the damage
 * its hit deals (see {@link ProjectileDefinition} for the damage and blast rules).
 *
 * <p>A projectile can be told to pass through one enemy without hitting it
 * ({@link #ignoreEnemy(Enemy)}). Secondary projectiles use this so they never hit the enemy
 * their parent already hit: a Crystal Burst's shards fly on through the enemy the core struck.
 */
public final class Projectile {

    private final Spell spell;
    private final String projectileTypeId;
    private final double velocityX;
    private final double velocityY;
    private final double width;
    private final double height;
    private final int damage;
    private final double blastSize;
    private Enemy ignoredEnemy;

    private double positionX;
    private double positionY;

    /**
     * Creates a projectile at the given top-left position.
     *
     * <p>This compatibility constructor uses the spell ID as the projectile type and deals
     * {@link ProjectileDefinition#DEFAULT_DAMAGE} to the enemy hit only. Use the
     * definition-based constructor when those settings differ.
     *
     * @param spell the spell represented by this projectile
     * @param positionX the initial left edge in world pixels
     * @param positionY the initial top edge in world pixels
     * @param velocityX horizontal movement in pixels per tick
     * @param velocityY vertical movement in pixels per tick
     * @param width the positive, finite hitbox width in pixels
     * @param height the positive, finite hitbox height in pixels
     * @throws NullPointerException if spell is null
     * @throws IllegalArgumentException if position or velocity is not finite,
     *                                  or either dimension is not positive and finite
     */
    public Projectile(Spell spell, double positionX, double positionY,
                      double velocityX, double velocityY,
                      double width, double height) {
        this(spell, Objects.requireNonNull(spell).getId(), positionX, positionY,
                velocityX, velocityY, width, height, ProjectileDefinition.DEFAULT_DAMAGE, 0);
    }

    /**
     * Creates an instance from a definition with a fixed supplied velocity.
     *
     * @param definition non-null identity, hitbox and damage settings
     * @param positionX initial left edge
     * @param positionY initial top edge
     * @param velocityX finite horizontal pixels per tick, unchanged during flight
     * @param velocityY finite vertical pixels per tick, unchanged during flight
     * @throws NullPointerException if definition is null
     * @throws IllegalArgumentException if position or velocity is not finite
     */
    public Projectile(ProjectileDefinition definition, double positionX, double positionY,
                      double velocityX, double velocityY) {
        this(definition.getSpell(), definition.getProjectileTypeId(), positionX, positionY,
                velocityX, velocityY, definition.getWidth(), definition.getHeight(),
                definition.getDamage(), definition.getBlastSize());
    }

    private Projectile(Spell spell, String projectileTypeId, double positionX, double positionY,
                       double velocityX, double velocityY, double width, double height,
                       int damage, double blastSize) {
        this.spell = Objects.requireNonNull(spell, "Spell must not be null");
        this.projectileTypeId = Objects.requireNonNull(projectileTypeId);

        if (!Double.isFinite(positionX) || !Double.isFinite(positionY)) {
            throw new IllegalArgumentException("Position must be finite");
        }
        if (!Double.isFinite(velocityX) || !Double.isFinite(velocityY)) {
            throw new IllegalArgumentException("Velocity must be finite");
        }
        if (!Double.isFinite(width) || !Double.isFinite(height)
                || width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Projectile dimensions must be positive and finite");
        }

        this.positionX = positionX;
        this.positionY = positionY;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.width = width;
        this.height = height;
        this.damage = damage;
        this.blastSize = blastSize;
    }

    /**
     * Advances the projectile by its fixed velocity for one game tick.
     */
    public void move() {
        positionX += velocityX;
        positionY += velocityY;
    }

    /**
     * Makes this projectile pass through the given enemy without hitting or damaging it.
     *
     * @param enemy the enemy to pass through; replaces any enemy ignored before
     */
    public void ignoreEnemy(Enemy enemy) {
        ignoredEnemy = enemy;
    }

    /**
     * Returns whether this projectile passes through the given enemy.
     *
     * @param enemy the enemy to check
     * @return {@code true} if it is the enemy set with {@link #ignoreEnemy(Enemy)}
     */
    public boolean ignores(Enemy enemy) {
        return enemy != null && enemy == ignoredEnemy;
    }

    /**
     * Returns the health this projectile's hit removes from each enemy it reaches.
     *
     * @return the damage per enemy, not negative
     */
    public int getDamage() {
        return damage;
    }

    /**
     * Returns the side of the square around the impact that the hit also damages.
     *
     * @return the blast size in world pixels; 0 when only the enemy hit is damaged
     */
    public double getBlastSize() {
        return blastSize;
    }

    /**
     * Returns the spell represented by this projectile.
     *
     * @return the associated spell
     */
    public Spell getSpell() {
        return spell;
    }

    /**
     * Returns the domain projectile type, independently of spell identity.
     *
     * @return the domain projectile type, independent of spell identity
     */
    public String getProjectileTypeId() {
        return projectileTypeId;
    }

    /**
     * Returns the fixed horizontal velocity in pixels per tick.
     *
     * @return the fixed horizontal displacement in pixels per tick
     */
    public double getVelocityX() {
        return velocityX;
    }

    /**
     * Returns the fixed vertical velocity in pixels per tick.
     *
     * @return the fixed vertical displacement in pixels per tick
     */
    public double getVelocityY() {
        return velocityY;
    }

    /**
     * Returns the projectile's left edge.
     *
     * @return the horizontal position in world pixels
     */
    public double getX() {
        return positionX;
    }

    /**
     * Returns the projectile's top edge.
     *
     * @return the vertical position in world pixels
     */
    public double getY() {
        return positionY;
    }

    /**
     * Returns a hitbox at the projectile's current position.
     *
     * @return a new immutable hitbox with this projectile's position and dimensions
     */
    public Hitbox getHitbox() {
        return new Hitbox(positionX, positionY, width, height);
    }
}
