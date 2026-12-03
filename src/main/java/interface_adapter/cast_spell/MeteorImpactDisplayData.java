package interface_adapter.cast_spell;

/** One new ground impact, emitted once whether or not an enemy was hit. */
public final class MeteorImpactDisplayData {
    private final long castId;
    private final double worldX;
    private final double worldY;

    /**
     * Captures a resolved landing without live gameplay references.
     *
     * @param castId nonnegative session-local cast identity
     * @param x finite landing world x
     * @param y finite landing world y
     * @throws IllegalArgumentException if identity or coordinates are invalid
     */
    public MeteorImpactDisplayData(long castId, double x, double y) {
        if (castId < 0 || !Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Invalid meteor impact");
        }
        this.castId = castId;
        this.worldX = x;
        this.worldY = y;
    }

    /**
     * Returns the nonnegative session-local cast identity.
     *
     * @return the nonnegative session-local cast identity
     */
    public long getCastId() {
        return castId;
    }

    /**
     * Returns the finite landing world x.
     *
     * @return the finite landing world x
     */
    public double getX() {
        return worldX;
    }

    /**
     * Returns the finite landing world y.
     *
     * @return the finite landing world y
     */
    public double getY() {
        return worldY;
    }
}
