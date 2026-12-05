package data_access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.BasicTileType;
import entity.TileMap;
import entity.TileType;
import org.junit.jupiter.api.Test;

/** Checks that line of sight follows the arena's walkable tiles. */
class TerrainLineOfSightDataAccessObjectTest {
    @Test
    void wallTileBlocksSightAndOpenFloorDoesNot() {
        TileType floor = new BasicTileType(0, true);
        TileType wall = new BasicTileType(1, false);
        TerrainLineOfSightDataAccessObject sight = new TerrainLineOfSightDataAccessObject(
                new TileMap(new TileType[][] {{floor, wall, floor}, {floor, floor, floor}}, 32));
        assertFalse(sight.hasLineOfSight(16, 16, 80, 16));
        assertTrue(sight.hasLineOfSight(16, 48, 80, 48));
    }

    @Test
    void rejectsMissingTerrain() {
        assertThrows(NullPointerException.class,
                () -> new TerrainLineOfSightDataAccessObject(null));
    }
}
