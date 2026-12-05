package data_access;

import entity.TileMap;
import java.util.Objects;
import use_case.cast_spell.LineOfSightDataAccessInterface;

/** Answers line-of-sight questions from the arena's loaded terrain. */
public final class TerrainLineOfSightDataAccessObject implements LineOfSightDataAccessInterface {
    private final TileMap terrain;

    /**
     * Creates a line-of-sight check over the arena shared with movement and the mob waves.
     *
     * @param terrain the loaded arena
     * @throws NullPointerException if terrain is null
     */
    public TerrainLineOfSightDataAccessObject(TileMap terrain) {
        this.terrain = Objects.requireNonNull(terrain, "Terrain must not be null");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Uses {@link TileMap#isLineWalkable(double, double, double, double)}, so the same
     * tiles that stop mobs stop the line.
     */
    @Override
    public boolean hasLineOfSight(double fromX, double fromY, double toX, double toY) {
        return terrain.isLineWalkable(fromX, fromY, toX, toY);
    }
}
