package entity;

/** Immutable terrain with a numeric ID and a fixed walking rule. */
public final class BasicTileType implements TileType {
    private final int id;
    private final boolean walkable;

    /**
     * Defines a terrain type that can be shared by every map cell with its ID.
     *
     * @param id the terrain identifier, unique within its registry
     * @param walkable whether characters can walk on this terrain
     */
    public BasicTileType(int id, boolean walkable) {
        this.id = id;
        this.walkable = walkable;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public boolean isWalkable() {
        return walkable;
    }
}
