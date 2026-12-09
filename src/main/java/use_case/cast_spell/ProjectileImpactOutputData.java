package use_case.cast_spell;

/**
 * An immutable event locating a projectile's centre at its first enemy contact.
 */
public final class ProjectileImpactOutputData {
    private final String spellId;
    private final String projectileTypeId;
    private final double positionX;
    private final double positionY;

    /**
     * Creates an impact event for visual playback.
     *
     * <p>This compatibility constructor uses the spell ID as the projectile type.
     * Use the explicit-type constructor when those identities differ.
     *
     * @param spellId the spell whose projectile hit an enemy
     * @param positionX the projectile centre's horizontal world coordinate at contact
     * @param positionY the projectile centre's vertical world coordinate at contact
     */
    public ProjectileImpactOutputData(String spellId, double positionX, double positionY) {
        this(spellId, spellId, positionX, positionY);
    }

    /**
     * Creates values with separate spell identity and domain projectile type.
     *
     * @param spellId originating spell
     * @param projectileTypeId domain projectile type
     * @param positionX impact centre X
     * @param positionY impact centre Y
     */
    public ProjectileImpactOutputData(String spellId, String projectileTypeId,
                                      double positionX, double positionY) {
        this.spellId = spellId;
        this.projectileTypeId = projectileTypeId;
        this.positionX = positionX;
        this.positionY = positionY;
    }

    /**
     * Returns the domain projectile type used for renderer registration.
     *
     * @return the domain projectile type used to select its renderer
     */
    public String getProjectileTypeId() {
        return projectileTypeId;
    }

    /**
     * Returns the impacting spell's identifier.
     *
     * @return the spell's identifier
     */
    public String getSpellId() {
        return spellId;
    }

    /**
     * Returns the impact centre's horizontal world coordinate.
     *
     * @return the impact centre's x, in world pixels
     */
    public double getX() {
        return positionX;
    }

    /**
     * Returns the impact centre's vertical world coordinate.
     *
     * @return the impact centre's y, in world pixels
     */
    public double getY() {
        return positionY;
    }
}