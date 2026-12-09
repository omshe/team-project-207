package use_case.load_map;

/** An immutable request identifying the map to load. */
public final class LoadMapInputData {
    private final String mapName;

    /**
     * Stores the name unchanged; the interactor handles missing or blank names.
     *
     * @param mapName the name of the map resource to load; may be null or blank
     */
    public LoadMapInputData(String mapName) {
        this.mapName = mapName;
    }

    /**
     * Returns the requested map name, unchanged.
     *
     * @return the map name, which may be null or blank
     */
    public String getMapName() {
        return mapName;
    }
}
